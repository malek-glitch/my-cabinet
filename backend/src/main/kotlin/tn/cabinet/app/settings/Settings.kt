package tn.cabinet.app.settings

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import java.time.Instant
import java.util.UUID

enum class SettingType { BOOLEAN, STRING, INTEGER }

/**
 * Every runtime setting, declared once with its type and default. A missing database row
 * means "use the default", so the table only holds deliberate changes and a fresh database
 * behaves exactly like a live one. `clientVisible` settings are served to the frontend
 * through `GET /api/v1/public/config`.
 */
enum class Setting(
    val key: String,
    val type: SettingType,
    val default: String,
    val clientVisible: Boolean,
    val description: String,
) {
    IDLE_LOCK_MINUTES(
        key = "security.idleLockMinutes",
        type = SettingType.INTEGER,
        default = "15",
        clientVisible = true,
        description = "Minutes without activity before the app locks and asks for the password again. 0 turns it off.",
    ),
    PRINT_SHOW_AGE(
        key = "print.showAge",
        type = SettingType.BOOLEAN,
        default = "true",
        clientVisible = true,
        description = "Print the patient's age next to their name on prescriptions.",
    ),
    ;

    companion object {
        fun byKey(key: String): Setting? = entries.firstOrNull { it.key == key }
    }
}

@Entity
@Table(name = "app_settings")
class AppSetting(
    @Id
    @Column(name = "key", length = 100)
    val key: String,

    @Column(name = "value", nullable = false, columnDefinition = "text")
    var value: String,

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant,

    @Column(name = "updated_by")
    var updatedBy: UUID? = null,
)

interface AppSettingRepository : JpaRepository<AppSetting, String>
