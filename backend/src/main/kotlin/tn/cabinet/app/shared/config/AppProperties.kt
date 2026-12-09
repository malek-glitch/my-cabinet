package tn.cabinet.app.shared.config

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated
import java.time.Duration

/**
 * Every `app.*` setting, bound once at startup and validated, so a missing or weak
 * secret stops the boot instead of failing on the first request.
 * Each value maps to an environment variable in `application.yml`; see docs/CONFIGURATION.md.
 */
@Validated
@ConfigurationProperties(prefix = "app")
data class AppProperties(
    @field:NotBlank val name: String = "Cabinet Dr Larbi",
    /** The cabinet's time zone: appointment times are wall-clock times there. */
    @field:NotBlank val timeZone: String = "Africa/Tunis",
    @field:Valid val auth: Auth = Auth(),
    val cors: Cors = Cors(),
    val admin: Admin = Admin(),
    val rateLimit: RateLimit = RateLimit(),
    val audit: Audit = Audit(),
) {
    data class Auth(
        /** HMAC key for access tokens, 32+ characters. Rotating it is transparent: clients refresh (sessions live in the database). */
        @field:Size(min = 32, message = "must be at least 32 characters (set JWT_SECRET)")
        val jwtSecret: String = "",
        val issuer: String = "my-cabinet",
        val accessTokenTtl: Duration = Duration.ofMinutes(15),
        /** Sliding: every refresh pushes the session's expiry this far into the future. */
        val refreshTokenTtl: Duration = Duration.ofDays(30),
        /** A rotated refresh token may be replayed this long before it counts as theft (two tabs racing). */
        val refreshReuseGrace: Duration = Duration.ofSeconds(10),
    )

    data class Cors(
        /** Only needed when the browser calls the API from another origin (Capacitor, separate API domain). */
        val allowedOrigins: List<String> = emptyList(),
    )

    /** The dentist's account, created at first startup only (AdminBootstrap). */
    data class Admin(val email: String = "", val password: String = "", val fullName: String = "")

    data class RateLimit(
        val enabled: Boolean = true,
        val policies: Map<String, Policy> = emptyMap(),
    ) {
        data class Policy(val capacity: Long, val period: Duration)
    }

    data class Audit(val retention: Duration = Duration.ofDays(365))
}
