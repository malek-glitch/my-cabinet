package tn.cabinet.app.auth

import org.junit.jupiter.api.Test
import tn.cabinet.app.auth.service.Totp
import tn.cabinet.app.support.IntegrationTest
import java.time.Instant

class TotpIntegrationTest : IntegrationTest() {

    private fun codeFor(secret: String, offsetSteps: Long = 0) = Totp.code(secret, Totp.step(Instant.now()) + offsetSteps)

    @Test
    fun `two-factor sign-in is enabled, requires the code, refuses replays, and can be disabled`() {
        val email = uniqueEmail("totp")
        val session = signUp(email)
        val setup = postJson("/api/v1/me/totp/setup", emptyMap<String, Any>(), session.accessToken)
            .andExpect { status { isOk() } }
            .bodyJson()
        val secret = setup["secret"].asString()

        postJson("/api/v1/me/totp", mapOf("secret" to secret, "code" to "000000", "password" to PASSWORD), session.accessToken)
            .andExpect { status { isEqualTo(422) }; jsonPath("$.fields.code.code") { value("Incorrect") } }
        postJson("/api/v1/me/totp", mapOf("secret" to secret, "code" to codeFor(secret), "password" to "wrong"), session.accessToken)
            .andExpect { status { isEqualTo(422) }; jsonPath("$.fields.password.code") { value("Incorrect") } }
        postJson("/api/v1/me/totp", mapOf("secret" to secret, "code" to codeFor(secret, -1), "password" to PASSWORD), session.accessToken)
            .andExpect { status { isOk() }; jsonPath("$.totpEnabled") { value(true) } }

        // The password alone is no longer enough.
        postJson("/api/v1/auth/login", mapOf("email" to email, "password" to PASSWORD))
            .andExpect { status { isUnauthorized() }; jsonPath("$.code") { value("auth.totp_required") } }
        postJson("/api/v1/auth/login", mapOf("email" to email, "password" to PASSWORD, "code" to "123456"))
            .andExpect { status { isUnauthorized() }; jsonPath("$.code") { value("auth.totp_invalid") } }
        val code = codeFor(secret)
        postJson("/api/v1/auth/login", mapOf("email" to email, "password" to PASSWORD, "code" to code))
            .andExpect { status { isOk() } }
        // The same code can't be used twice.
        postJson("/api/v1/auth/login", mapOf("email" to email, "password" to PASSWORD, "code" to code))
            .andExpect { status { isUnauthorized() }; jsonPath("$.code") { value("auth.totp_invalid") } }

        deleteAuthed("/api/v1/me/totp", session.accessToken, mapOf("password" to PASSWORD))
            .andExpect { status { isOk() }; jsonPath("$.totpEnabled") { value(false) } }
        postJson("/api/v1/auth/login", mapOf("email" to email, "password" to PASSWORD)).andExpect { status { isOk() } }
    }

    @Test
    fun `the lock screen checks the password without a new session`() {
        val session = signUp()
        postJson("/api/v1/me/verify-password", mapOf("password" to "nope"), session.accessToken)
            .andExpect { status { isEqualTo(422) } }
        postJson("/api/v1/me/verify-password", mapOf("password" to PASSWORD), session.accessToken)
            .andExpect { status { isNoContent() } }
        getAuthed("/api/v1/me/sessions", session.accessToken).andExpect { jsonPath("$.length()") { value(1) } }
    }
}
