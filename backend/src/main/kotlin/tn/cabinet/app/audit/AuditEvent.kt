package tn.cabinet.app.audit

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import tn.cabinet.app.shared.persistence.BaseEntity
import java.time.Instant
import java.util.UUID

/** Append-only record of security and admin actions. Ids are snapshots, not foreign keys, so history survives deletes. */
@Entity
@Table(name = "audit_events")
class AuditEvent(
    @Column(name = "occurred_at", nullable = false, updatable = false)
    val occurredAt: Instant,

    @Column(name = "actor_id", updatable = false)
    val actorId: UUID?,

    @Column(name = "actor_email", length = 254, updatable = false)
    val actorEmail: String?,

    @Column(name = "action", nullable = false, length = 64, updatable = false)
    val action: String,

    @Column(name = "target_type", length = 32, updatable = false)
    val targetType: String?,

    @Column(name = "target_id", length = 64, updatable = false)
    val targetId: String?,

    @Column(name = "target_label", length = 254, updatable = false)
    val targetLabel: String?,

    @Column(name = "ip_address", length = 64, updatable = false)
    val ipAddress: String?,

    /** JSON object as text (no JSONB mapping needed: it is only displayed). */
    @Column(name = "details", columnDefinition = "text", updatable = false)
    val details: String?,
) : BaseEntity()

interface AuditEventRepository : JpaRepository<AuditEvent, UUID>, JpaSpecificationExecutor<AuditEvent> {
    @Modifying
    @Query("delete from AuditEvent e where e.occurredAt < :before")
    fun deleteOlderThan(before: Instant): Int
}

object AuditActions {
    const val USER_LOGGED_IN = "user.logged_in"
    const val USER_LOGIN_FAILED = "user.login_failed"
    const val USER_PASSWORD_CHANGED = "user.password_changed"
    const val USER_PASSWORD_RESET = "user.password_reset"
    const val USER_PROFILE_UPDATED = "user.profile_updated"
    const val USER_SESSIONS_REVOKED = "user.sessions_revoked"
    const val USER_TOTP_ENABLED = "user.totp_enabled"
    const val USER_TOTP_DISABLED = "user.totp_disabled"
    const val USER_UNLOCK_FAILED = "user.unlock_failed"
    const val REFRESH_REUSE_DETECTED = "security.refresh_reuse_detected"
    const val PATIENT_ARCHIVED = "patient.archived"
    const val PATIENT_RESTORED = "patient.restored"
    const val VISIT_DELETED = "visit.deleted"
    const val PRESCRIPTION_PRINTED = "prescription.printed"
    const val ADMIN_SETTING_CHANGED = "admin.setting_changed"
    const val ADMIN_BOOTSTRAPPED = "system.admin_bootstrapped"
}
