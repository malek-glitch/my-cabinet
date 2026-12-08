package tn.cabinet.app.auth.service

import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.SpringApplication
import org.springframework.context.ApplicationContext
import org.springframework.core.annotation.Order
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component
import org.springframework.transaction.support.TransactionTemplate
import tn.cabinet.app.audit.AuditActions
import tn.cabinet.app.audit.AuditService
import tn.cabinet.app.shared.security.Secrets
import tn.cabinet.app.shared.security.UserSecurityStateCache
import tn.cabinet.app.user.model.Role
import tn.cabinet.app.user.repository.UserRepository
import kotlin.system.exitProcess

/**
 * There is no email, so no "forgot password" link. On the server instead:
 *
 *     docker compose run --rm backend --reset-password
 *
 * sets a new random password on the account, turns two-factor sign-in off, signs out every
 * device, prints the password once and exits. Sign in with it, then change it under Settings → Security.
 */
@Component
@Order(2)
class PasswordResetCommand(
    private val users: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val sessions: SessionService,
    private val audit: AuditService,
    private val stateCache: UserSecurityStateCache,
    private val tx: TransactionTemplate,
    private val context: ApplicationContext,
) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {
        if (!args.containsOption(OPTION)) return
        val password = Secrets.randomToken().take(16)
        val email = tx.execute {
            val user = users.findFirstByRoleOrderByCreatedAtAsc(Role.ADMIN) ?: return@execute null
            user.passwordHash = passwordEncoder.encode(password)
            user.bumpSecurityVersion()
            // Losing the password often means losing the phone too: server access is the recovery.
            user.disableTotp()
            sessions.revokeAll(user.id, "password_reset")
            audit.record(AuditActions.USER_PASSWORD_RESET, target = user)
            stateCache.evict(user.id)
            user.email
        }
        if (email == null) {
            System.err.println("No account to reset. Set ADMIN_EMAIL and ADMIN_PASSWORD and start the app once.")
        } else {
            println("\nPassword reset for $email\nNew password: $password\nTwo-factor sign-in is off and every device has been signed out. Change this password after signing in.\n")
        }
        exitProcess(SpringApplication.exit(context, { if (email == null) 1 else 0 }))
    }

    companion object {
        const val OPTION = "reset-password"
    }
}
