package tn.cabinet.app.shared.config

import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component

/** Refuses to run in production with example secrets (JWT_SECRET, ADMIN_PASSWORD). */
@Component
@Profile("prod")
class ProductionChecks(private val props: AppProperties) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {
        check(PLACEHOLDERS.none { props.auth.jwtSecret.contains(it, ignoreCase = true) }) {
            "JWT_SECRET still holds an example value. Generate one with: openssl rand -base64 48"
        }
        // Only used to create the account on an empty database, but then it guards patient files.
        check(PLACEHOLDERS.none { props.admin.password.contains(it, ignoreCase = true) }) {
            "ADMIN_PASSWORD still holds an example value. Choose a real password (deploy/setup.sh generates one)."
        }
    }

    private companion object {
        val PLACEHOLDERS = listOf("change-me", "changeme", "dev-only", "example")
    }
}
