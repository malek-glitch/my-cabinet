package tn.cabinet.app

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling
import tn.cabinet.app.auth.service.PasswordResetCommand
import java.io.File

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
class MyCabinetApplication

fun main(args: Array<String>) {
    // SQLite creates the database file but not its folder.
    File(System.getenv("DATA_DIR") ?: "./data").mkdirs()
    runApplication<MyCabinetApplication>(*args) {
        // `--reset-password` is a one-off command (see PasswordResetCommand): a random port keeps it
        // from clashing with the running app. The security config needs a web context, so it stays.
        if (args.any { it.startsWith("--${PasswordResetCommand.OPTION}") }) setDefaultProperties(mapOf("server.port" to "0"))
    }
}
