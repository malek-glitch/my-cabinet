package tn.cabinet.app.auth.service

import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import tn.cabinet.app.audit.AuditActions
import tn.cabinet.app.audit.AuditService
import tn.cabinet.app.auth.dto.LoginRequest
import tn.cabinet.app.auth.dto.TokenResponse
import tn.cabinet.app.shared.error.ForbiddenException
import tn.cabinet.app.shared.error.UnauthorizedException
import tn.cabinet.app.shared.web.ClientContext
import tn.cabinet.app.user.repository.UserRepository
import java.time.Clock

@Service
class AuthService(
    private val users: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val sessions: SessionService,
    private val audit: AuditService,
    private val clock: Clock,
) {
    /** Compared against when the email is unknown, so "no such user" costs as much as "wrong password". */
    private val dummyHash by lazy { passwordEncoder.encode("my-cabinet-timing-equaliser")!! }

    @Transactional
    fun login(request: LoginRequest, ctx: ClientContext): TokenResponse {
        val user = users.findByEmail(normalizeEmail(request.email))
        val hash = user?.passwordHash
        if (user == null || hash == null) {
            passwordEncoder.matches(request.password, dummyHash)
            throw invalidCredentials()
        }
        if (!passwordEncoder.matches(request.password, hash)) {
            audit.recordIndependently(AuditActions.USER_LOGIN_FAILED, target = user, ctx = ctx)
            throw invalidCredentials()
        }
        if (!user.enabled) throw ForbiddenException("auth.account_disabled", "This account has been disabled")
        if (user.totpEnabled) {
            val code = request.code?.takeIf { it.isNotBlank() }
                ?: throw UnauthorizedException("auth.totp_required", "Enter the code from your authenticator app")
            val step = Totp.matchingStep(user.totpSecret!!, code, clock.instant())
            if (step == null || step <= (user.totpLastStep ?: Long.MIN_VALUE)) {
                audit.recordIndependently(AuditActions.USER_LOGIN_FAILED, target = user, ctx = ctx)
                throw UnauthorizedException("auth.totp_invalid", "This code is wrong or has already been used")
            }
            user.totpLastStep = step
        }
        if (passwordEncoder.upgradeEncoding(hash)) user.passwordHash = passwordEncoder.encode(request.password)
        user.lastLoginAt = clock.instant()
        audit.record(AuditActions.USER_LOGGED_IN, actor = user, ctx = ctx)
        return sessions.startSession(user, ctx)
    }

    fun refresh(refreshToken: String, ctx: ClientContext): TokenResponse = sessions.refresh(refreshToken, ctx)

    fun logout(refreshToken: String) = sessions.revokeByRefreshToken(refreshToken, "logout")

    private fun invalidCredentials() = UnauthorizedException("auth.invalid_credentials", "Invalid email or password")

    companion object {
        fun normalizeEmail(email: String): String = email.trim().lowercase()
    }
}
