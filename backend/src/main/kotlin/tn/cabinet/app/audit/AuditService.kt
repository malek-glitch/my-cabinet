package tn.cabinet.app.audit

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.domain.Specification
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import tn.cabinet.app.shared.persistence.LIKE_ESCAPE
import tn.cabinet.app.shared.persistence.containsPattern
import tn.cabinet.app.shared.persistence.startsWithPattern
import tn.cabinet.app.shared.web.ClientContext
import tn.cabinet.app.user.model.User
import tools.jackson.databind.json.JsonMapper
import java.time.Clock
import java.time.Instant
import java.util.UUID

data class AuditSubject(val type: String, val id: UUID, val label: String)

/**
 * Writes in the caller's transaction: if the business change rolls back, so does its audit row.
 */
@Service
class AuditService(
    private val events: AuditEventRepository,
    private val jsonMapper: JsonMapper,
    private val clock: Clock,
) {
    @Transactional
    fun record(
        action: String,
        actor: User? = null,
        target: User? = null,
        ctx: ClientContext? = null,
        details: Map<String, Any?> = emptyMap(),
        actorId: UUID? = actor?.id,
        /** What the event is about when it isn't a user (a patient, a prescription...). */
        subject: AuditSubject? = null,
    ) {
        events.save(
            AuditEvent(
                occurredAt = clock.instant(),
                actorId = actorId,
                actorEmail = actor?.email,
                action = action,
                targetType = subject?.type ?: target?.let { "user" },
                targetId = subject?.id?.toString() ?: target?.id?.toString(),
                targetLabel = subject?.label ?: target?.email,
                ipAddress = ctx?.ipAddress,
                details = details.takeIf { it.isNotEmpty() }?.let(jsonMapper::writeValueAsString),
            ),
        )
    }

    /**
     * Commits on its own, for events about a request that then fails (a rejected login):
     * recorded in the caller's transaction, they would roll back with it.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun recordIndependently(action: String, target: User? = null, ctx: ClientContext? = null) =
        record(action, target = target, ctx = ctx)

    /** [action] matches as a prefix (`admin.` → every admin action); [query] searches actor and target emails. */
    @Transactional(readOnly = true)
    fun search(action: String?, query: String?, pageable: Pageable): Page<AuditEvent> {
        var spec = Specification.unrestricted<AuditEvent>()
        if (!action.isNullOrBlank()) {
            spec = spec.and { root, _, cb -> cb.like(root.get("action"), startsWithPattern(action), LIKE_ESCAPE) }
        }
        if (!query.isNullOrBlank()) {
            val pattern = containsPattern(query)
            spec = spec.and { root, _, cb ->
                cb.or(
                    cb.like(cb.lower(root.get("actorEmail")), pattern, LIKE_ESCAPE),
                    cb.like(cb.lower(root.get("targetLabel")), pattern, LIKE_ESCAPE),
                )
            }
        }
        return events.findAll(spec, pageable)
    }

    @Transactional
    fun purgeOlderThan(cutoff: Instant): Int = events.deleteOlderThan(cutoff)
}
