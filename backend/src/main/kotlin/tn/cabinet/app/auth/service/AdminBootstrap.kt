package tn.cabinet.app.auth.service

import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.core.annotation.Order
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tn.cabinet.app.audit.AuditActions
import tn.cabinet.app.audit.AuditService
import tn.cabinet.app.shared.config.AppProperties
import tn.cabinet.app.user.model.Role
import tn.cabinet.app.user.model.User
import tn.cabinet.app.user.repository.UserRepository

/**
 * Creates the dentist's account from ADMIN_EMAIL / ADMIN_PASSWORD, but only while the database
 * has no account at all. Once one exists these variables are ignored, so changing them later
 * can't silently replace the password (use `--reset-password` for that).
 */
@Component
@Order(1)
class AdminBootstrap(
    private val users: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val audit: AuditService,
    private val props: AppProperties,
) : ApplicationRunner {

    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional
    override fun run(args: ApplicationArguments) {
        if (users.existsByRole(Role.ADMIN)) return
        val email = props.admin.email.trim().lowercase()
        if (email.isEmpty()) {
            log.warn("No account exists. Set ADMIN_EMAIL and ADMIN_PASSWORD to create one at startup.")
            return
        }
        if (!PasswordPolicy.isAcceptable(props.admin.password)) {
            log.error("ADMIN_PASSWORD must be {} to {} characters: account {} was not created", PasswordPolicy.MIN_LENGTH, PasswordPolicy.MAX_LENGTH, email)
            return
        }
        val admin = users.save(
            User(
                email = email,
                fullName = props.admin.fullName.ifBlank { "Docteur" },
                passwordHash = passwordEncoder.encode(props.admin.password),
                role = Role.ADMIN,
            ),
        )
        log.info("Created account {}", email)
        audit.record(AuditActions.ADMIN_BOOTSTRAPPED, target = admin)
    }
}
