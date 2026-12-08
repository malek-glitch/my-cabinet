package tn.cabinet.app.user.service

import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import tn.cabinet.app.audit.AuditActions
import tn.cabinet.app.audit.AuditService
import tn.cabinet.app.auth.service.SessionService
import tn.cabinet.app.shared.error.FieldValidationException
import tn.cabinet.app.shared.error.NotFoundException
import tn.cabinet.app.shared.security.CurrentUser
import tn.cabinet.app.shared.web.ClientContext
import tn.cabinet.app.user.dto.ChangePasswordRequest
import tn.cabinet.app.user.dto.MeResponse
import tn.cabinet.app.user.dto.UpdateProfileRequest
import tn.cabinet.app.user.model.User
import tn.cabinet.app.user.repository.UserRepository
import java.util.UUID

/** What the signed-in user can do to their own account. */
@Service
class UserService(
    private val users: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val sessions: SessionService,
    private val audit: AuditService,
) {
    @Transactional(readOnly = true)
    fun me(current: CurrentUser): MeResponse = MeResponse.of(load(current.id))

    @Transactional
    fun updateProfile(current: CurrentUser, request: UpdateProfileRequest, ctx: ClientContext): MeResponse {
        val user = load(current.id)
        request.fullName?.trim()?.let { name ->
            if (name != user.fullName) {
                audit.record(AuditActions.USER_PROFILE_UPDATED, actor = user, target = user, ctx = ctx, details = mapOf("fullName" to name))
                user.fullName = name
            }
        }
        return MeResponse.of(user)
    }

    /**
     * Signs out every other device and invalidates this device's access token too (security
     * version bump): the client refreshes once and carries on.
     */
    @Transactional
    fun changePassword(current: CurrentUser, request: ChangePasswordRequest, ctx: ClientContext) {
        val user = load(current.id)
        val existing = user.passwordHash
        if (existing == null || !passwordEncoder.matches(request.currentPassword, existing)) {
            throw FieldValidationException("currentPassword", "Incorrect", "is incorrect")
        }
        user.passwordHash = passwordEncoder.encode(request.newPassword)
        user.bumpSecurityVersion()
        sessions.revokeAll(user.id, "password_changed", keep = current.sessionId)
        audit.record(AuditActions.USER_PASSWORD_CHANGED, actor = user, target = user, ctx = ctx)
    }

    @Transactional
    fun revokeOtherSessions(current: CurrentUser, ctx: ClientContext): Int {
        val user = load(current.id)
        val revoked = sessions.revokeAll(user.id, "signed_out_elsewhere", keep = current.sessionId)
        audit.record(AuditActions.USER_SESSIONS_REVOKED, actor = user, target = user, ctx = ctx, details = mapOf("count" to revoked))
        return revoked
    }

    fun load(id: UUID): User = users.findById(id).orElseThrow { NotFoundException("user.not_found", "User not found") }
}
