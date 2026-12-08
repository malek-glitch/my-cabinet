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
    /** INTEGER settings: allowed range. */
    val range: IntRange? = null,
    /** STRING settings: allowed values (empty = free text). */
    val choices: List<String> = emptyList(),
) {
    IDLE_LOCK_MINUTES(
        key = "security.idleLockMinutes",
        type = SettingType.INTEGER,
        default = "15",
        clientVisible = true,
        description = "Minutes without activity before the app locks and asks for the password again. 0 turns it off.",
        range = 0..240,
    ),
    PRINT_PAPER(
        key = "print.paper",
        type = SettingType.STRING,
        default = "A5",
        clientVisible = true,
        description = "Prescription paper: A5 sheets, or the top half of A4 sheets.",
        choices = listOf("A5", "A4_TOP"),
    ),
    PRINT_NAME_TOP(
        key = "print.nameTop",
        type = SettingType.INTEGER,
        default = "42",
        clientVisible = true,
        description = "Patient name: distance from the top of the sheet, in mm.",
        range = 0..297,
    ),
    PRINT_NAME_LEFT(
        key = "print.nameLeft",
        type = SettingType.INTEGER,
        default = "18",
        clientVisible = true,
        description = "Patient name: distance from the left edge, in mm.",
        range = 0..297,
    ),
    PRINT_DATE_TOP(
        key = "print.dateTop",
        type = SettingType.INTEGER,
        default = "42",
        clientVisible = true,
        description = "Date: distance from the top of the sheet, in mm.",
        range = 0..297,
    ),
    PRINT_DATE_LEFT(
        key = "print.dateLeft",
        type = SettingType.INTEGER,
        default = "100",
        clientVisible = true,
        description = "Date: distance from the left edge, in mm.",
        range = 0..297,
    ),
    PRINT_BODY_TOP(
        key = "print.bodyTop",
        type = SettingType.INTEGER,
        default = "58",
        clientVisible = true,
        description = "Medicines: top of the block, in mm.",
        range = 0..297,
    ),
    PRINT_BODY_LEFT(
        key = "print.bodyLeft",
        type = SettingType.INTEGER,
        default = "15",
        clientVisible = true,
        description = "Medicines: left edge of the block, in mm.",
        range = 0..297,
    ),
    PRINT_BODY_WIDTH(
        key = "print.bodyWidth",
        type = SettingType.INTEGER,
        default = "118",
        clientVisible = true,
        description = "Medicines: width of the block, in mm.",
        range = 20..210,
    ),
    PRINT_BODY_HEIGHT(
        key = "print.bodyHeight",
        type = SettingType.INTEGER,
        default = "120",
        clientVisible = true,
        description = "Medicines: height of the block, in mm. Text shrinks to fit.",
        range = 20..297,
    ),
    PRINT_FONT_SIZE(
        key = "print.fontSize",
        type = SettingType.INTEGER,
        default = "11",
        clientVisible = true,
        description = "Base font size of the printed text, in points.",
        range = 7..16,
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
