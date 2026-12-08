package tn.cabinet.app.auth.dto

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import tn.cabinet.app.user.dto.MeResponse
import java.time.Instant

// Request fields default to "" rather than being nullable: a missing field then fails
// Bean Validation with a 422 field error instead of a 400 from JSON binding.

data class LoginRequest(
    @field:NotBlank @field:Email
    val email: String = "",
    @field:NotBlank
    val password: String = "",
)

data class RefreshRequest(
    @field:NotBlank
    val refreshToken: String = "",
)

data class TokenResponse(
    val accessToken: String,
    val accessTokenExpiresAt: Instant,
    val refreshToken: String,
    val refreshTokenExpiresAt: Instant,
    val tokenType: String = "Bearer",
    val user: MeResponse,
)
