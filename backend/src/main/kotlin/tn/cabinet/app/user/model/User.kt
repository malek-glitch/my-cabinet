package tn.cabinet.app.user.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Table
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import tn.cabinet.app.shared.persistence.BaseEntity
import java.time.Instant

/** The dentist's account. Created at startup from ADMIN_EMAIL / ADMIN_PASSWORD (see AdminBootstrap). */
@Entity
@Table(name = "users")
class User(
    /** Unique and compared case-insensitively (`collate nocase`). Still normalised to lower case on input. */
    @Column(name = "email", nullable = false, unique = true)
    var email: String,

    @Column(name = "full_name", nullable = false, length = 120)
    var fullName: String,

    @Column(name = "password_hash")
    var passwordHash: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    var role: Role = Role.ADMIN,

    @Column(name = "enabled", nullable = false)
    var enabled: Boolean = true,

    /**
     * Embedded in access tokens as `sv`. Bumping it makes every outstanding access token
     * fail validation within ~30s (password change, password reset, "log out everywhere").
     */
    @Column(name = "security_version", nullable = false)
    var securityVersion: Int = 0,

    @Column(name = "last_login_at")
    var lastLoginAt: Instant? = null,

    /** Base32 TOTP secret; set only while two-factor sign-in is on. */
    @Column(name = "totp_secret")
    var totpSecret: String? = null,

    @Column(name = "totp_enabled_at")
    var totpEnabledAt: Instant? = null,

    /** Last TOTP time step accepted: an older or equal step is a replay. */
    @Column(name = "totp_last_step")
    var totpLastStep: Long? = null,
) : BaseEntity() {

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant = Instant.now()

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()

    val totpEnabled: Boolean get() = totpSecret != null && totpEnabledAt != null

    fun disableTotp() {
        totpSecret = null
        totpEnabledAt = null
        totpLastStep = null
    }

    fun bumpSecurityVersion() {
        securityVersion += 1
    }
}
