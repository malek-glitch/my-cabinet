package tn.cabinet.app.user.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import tn.cabinet.app.auth.service.ValidPassword
import tn.cabinet.app.user.model.Role
import tn.cabinet.app.user.model.User
import java.time.Instant
import java.util.UUID

data class MeResponse(
    val id: UUID,
    val email: String,
    val fullName: String,
    val role: Role,
    val totpEnabled: Boolean,
    val createdAt: Instant,
) {
    companion object {
        fun of(user: User) = MeResponse(user.id, user.email, user.fullName, user.role, user.totpEnabled, user.createdAt)
    }
}

data class TotpSetupResponse(
    /** Base32, for typing into the app by hand. */
    val secret: String,
    /** otpauth:// URI, for the QR code. */
    val uri: String,
)

data class EnableTotpRequest(
    @field:NotBlank
    val secret: String = "",
    @field:NotBlank
    val code: String = "",
    @field:NotBlank
    val password: String = "",
)

data class PasswordRequest(
    @field:NotBlank
    val password: String = "",
)

data class UpdateProfileRequest(
    @field:Size(max = 120)
    @field:Pattern(regexp = ".*\\S.*", message = "must not be blank")
    val fullName: String? = null,
)

data class ChangePasswordRequest(
    @field:NotBlank
    val currentPassword: String = "",
    @field:ValidPassword
    val newPassword: String = "",
)

data class SessionResponse(
    val id: UUID,
    val createdAt: Instant,
    val lastUsedAt: Instant,
    val expiresAt: Instant,
    val userAgent: String?,
    val ipAddress: String?,
    val current: Boolean,
)
