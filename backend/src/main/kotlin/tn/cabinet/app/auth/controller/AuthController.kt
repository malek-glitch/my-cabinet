package tn.cabinet.app.auth.controller

import io.swagger.v3.oas.annotations.security.SecurityRequirements
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import tn.cabinet.app.auth.dto.LoginRequest
import tn.cabinet.app.auth.dto.RefreshRequest
import tn.cabinet.app.auth.dto.TokenResponse
import tn.cabinet.app.auth.service.AuthService
import tn.cabinet.app.shared.security.RateLimited
import tn.cabinet.app.shared.web.ClientContext

/** No sign-up and no emailed links: the only account is created at startup (AdminBootstrap). */
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Auth")
@SecurityRequirements // public endpoints
class AuthController(private val auth: AuthService) {

    @PostMapping("/login")
    @RateLimited("login")
    fun login(@Valid @RequestBody request: LoginRequest, ctx: ClientContext): TokenResponse =
        auth.login(request, ctx)

    /** Exchanges a refresh token for a new pair. The presented token stops working. */
    @PostMapping("/refresh")
    @RateLimited("refresh")
    fun refresh(@Valid @RequestBody request: RefreshRequest, ctx: ClientContext): TokenResponse =
        auth.refresh(request.refreshToken, ctx)

    /** Revokes the session the refresh token belongs to. Idempotent. */
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logout(@Valid @RequestBody request: RefreshRequest) = auth.logout(request.refreshToken)
}
