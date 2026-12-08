package tn.cabinet.app.user.controller

import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import tn.cabinet.app.auth.service.SessionService
import tn.cabinet.app.shared.security.CurrentUser
import tn.cabinet.app.shared.security.RateLimited
import tn.cabinet.app.shared.web.ClientContext
import tn.cabinet.app.user.dto.ChangePasswordRequest
import tn.cabinet.app.user.dto.EnableTotpRequest
import tn.cabinet.app.user.dto.PasswordRequest
import tn.cabinet.app.user.dto.TotpSetupResponse
import tn.cabinet.app.user.dto.MeResponse
import tn.cabinet.app.user.dto.SessionResponse
import tn.cabinet.app.user.dto.UpdateProfileRequest
import tn.cabinet.app.user.service.UserService
import java.util.UUID

@RestController
@RequestMapping("/api/v1/me")
@Tag(name = "Me")
class MeController(
    private val users: UserService,
    private val sessions: SessionService,
) {
    @GetMapping
    fun me(user: CurrentUser): MeResponse = users.me(user)

    @PatchMapping
    fun update(user: CurrentUser, @Valid @RequestBody request: UpdateProfileRequest, ctx: ClientContext): MeResponse =
        users.updateProfile(user, request, ctx)

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RateLimited("login")
    fun changePassword(user: CurrentUser, @Valid @RequestBody request: ChangePasswordRequest, ctx: ClientContext) =
        users.changePassword(user, request, ctx)

    @GetMapping("/sessions")
    fun sessions(user: CurrentUser): List<SessionResponse> = sessions.listActive(user.id, user.sessionId)

    @DeleteMapping("/sessions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun revokeSession(user: CurrentUser, @PathVariable id: UUID) = sessions.revoke(user.id, id, "signed_out")

    /** Signs out every other device. */
    @DeleteMapping("/sessions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun revokeOtherSessions(user: CurrentUser, ctx: ClientContext) {
        users.revokeOtherSessions(user, ctx)
    }

    /** Step 1 of two-factor sign-in: a secret and its otpauth URI to scan. Nothing is saved yet. */
    @PostMapping("/totp/setup")
    fun setupTotp(user: CurrentUser): TotpSetupResponse = users.setupTotp(user)

    /** Step 2: a code from the app proves it has the secret; with the password, this turns it on. */
    @PostMapping("/totp")
    @RateLimited("login")
    fun enableTotp(user: CurrentUser, @Valid @RequestBody request: EnableTotpRequest, ctx: ClientContext): MeResponse =
        users.enableTotp(user, request, ctx)

    @DeleteMapping("/totp")
    @RateLimited("login")
    fun disableTotp(user: CurrentUser, @Valid @RequestBody request: PasswordRequest, ctx: ClientContext): MeResponse =
        users.disableTotp(user, request.password, ctx)

    /** Unlocks the idle lock screen: 204 if the password is right, 422 otherwise. */
    @PostMapping("/verify-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RateLimited("login")
    fun verifyPassword(user: CurrentUser, @Valid @RequestBody request: PasswordRequest, ctx: ClientContext) =
        users.verifyPassword(user, request.password, ctx)
}
