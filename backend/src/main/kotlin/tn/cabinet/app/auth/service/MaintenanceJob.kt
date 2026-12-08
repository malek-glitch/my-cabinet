package tn.cabinet.app.auth.service

import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tn.cabinet.app.audit.AuditService
import tn.cabinet.app.auth.repository.UserSessionRepository
import tn.cabinet.app.auth.repository.UserTokenRepository
import tn.cabinet.app.shared.config.AppProperties
import java.time.Clock
import java.time.Duration

/** Nightly cleanup of dead sessions, used/expired email tokens and old audit events. */
@Component
class MaintenanceJob(
    private val sessions: UserSessionRepository,
    private val tokens: UserTokenRepository,
    private val audit: AuditService,
    private val props: AppProperties,
    private val clock: Clock,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Scheduled(cron = "\${app.maintenance.cron:0 17 3 * * *}")
    @Transactional
    fun run() {
        val now = clock.instant()
        val keepFor = Duration.ofDays(7)
        val removedSessions = sessions.deleteStale(now.minus(keepFor))
        val removedTokens = tokens.deleteStale(now.minus(keepFor))
        val removedEvents = audit.purgeOlderThan(now.minus(props.audit.retention))
        log.info("Maintenance: removed {} sessions, {} email tokens, {} audit events", removedSessions, removedTokens, removedEvents)
    }
}
