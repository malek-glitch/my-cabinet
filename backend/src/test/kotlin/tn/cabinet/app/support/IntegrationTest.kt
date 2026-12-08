package tn.cabinet.app.support

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.patch
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import tn.cabinet.app.auth.dto.TokenResponse
import tn.cabinet.app.user.model.Role
import tn.cabinet.app.user.model.User
import tn.cabinet.app.user.repository.UserRepository
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.nio.file.Files
import java.util.UUID

/**
 * Base class for API tests: the whole app on a real SQLite file (fresh per test JVM, shared by
 * every cached Spring context), driven through MockMvc.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class IntegrationTest {

    @Autowired
    lateinit var mvc: MockMvc

    @Autowired
    lateinit var json: JsonMapper

    @Autowired
    lateinit var users: UserRepository

    @Autowired
    lateinit var passwordEncoder: PasswordEncoder

    fun uniqueEmail(prefix: String = "user") = "$prefix-${UUID.randomUUID().toString().take(8)}@my-cabinet.test"

    fun body(value: Any): String = json.writeValueAsString(value)

    fun postJson(path: String, payload: Any, token: String? = null): ResultActionsDsl = mvc.post(path) {
        contentType = MediaType.APPLICATION_JSON
        content = body(payload)
        token?.let { header(HttpHeaders.AUTHORIZATION, "Bearer $it") }
    }

    fun putJson(path: String, payload: Any, token: String? = null): ResultActionsDsl = mvc.put(path) {
        contentType = MediaType.APPLICATION_JSON
        content = body(payload)
        token?.let { header(HttpHeaders.AUTHORIZATION, "Bearer $it") }
    }

    fun patchJson(path: String, payload: Any, token: String? = null): ResultActionsDsl = mvc.patch(path) {
        contentType = MediaType.APPLICATION_JSON
        content = body(payload)
        token?.let { header(HttpHeaders.AUTHORIZATION, "Bearer $it") }
    }

    fun getAuthed(path: String, token: String?): ResultActionsDsl = mvc.get(path) {
        token?.let { header(HttpHeaders.AUTHORIZATION, "Bearer $it") }
    }

    fun deleteAuthed(path: String, token: String?, payload: Any? = null): ResultActionsDsl = mvc.delete(path) {
        token?.let { header(HttpHeaders.AUTHORIZATION, "Bearer $it") }
        payload?.let {
            contentType = MediaType.APPLICATION_JSON
            content = body(it)
        }
    }

    fun ResultActionsDsl.bodyJson(): JsonNode = json.readTree(andReturn().response.contentAsString)

    fun <T : Any> ResultActionsDsl.bodyAs(type: Class<T>): T = json.readValue(andReturn().response.contentAsString, type)

    /**
     * Creates a throwaway account and signs in. The app itself has no sign-up; tests use their
     * own accounts so that changing a password or revoking sessions never disturbs the shared admin.
     */
    fun signUp(email: String = uniqueEmail(), password: String = PASSWORD, role: Role = Role.ADMIN): TokenResponse {
        users.save(User(email = email, fullName = "Test User", passwordHash = passwordEncoder.encode(password), role = role))
        return login(email, password)
    }

    fun login(email: String, password: String = PASSWORD): TokenResponse =
        postJson("/api/v1/auth/login", mapOf("email" to email, "password" to password))
            .andExpect { status { isOk() } }
            .bodyAs(TokenResponse::class.java)

    fun adminLogin(): TokenResponse = login(ADMIN_EMAIL, ADMIN_PASSWORD)

    companion object {
        private val DB_FILE = Files.createTempDirectory("cabinet-test").resolve("cabinet.db").also { it.toFile().deleteOnExit() }

        @JvmStatic
        @DynamicPropertySource
        fun sqlite(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url") { "jdbc:sqlite:$DB_FILE" }
        }

        const val PASSWORD = "correct-horse-battery"
        const val ADMIN_EMAIL = "admin@my-cabinet.test"
        const val ADMIN_PASSWORD = "Admin-Password-1"
    }
}
