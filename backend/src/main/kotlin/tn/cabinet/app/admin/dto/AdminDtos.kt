package tn.cabinet.app.admin.dto

import jakarta.validation.constraints.Size
import tn.cabinet.app.settings.SettingType
import java.time.Instant
import java.util.UUID

data class AdminSettingResponse(
    val key: String,
    val type: SettingType,
    val value: String,
    val default: String,
    val clientVisible: Boolean,
    val description: String,
    val min: Int?,
    val max: Int?,
    val choices: List<String>,
)

data class UpdateSettingRequest(
    @field:Size(max = 2000)
    val value: String = "",
)

data class AuditEventResponse(
    val id: UUID,
    val occurredAt: Instant,
    val action: String,
    val actorId: UUID?,
    val actorEmail: String?,
    val targetType: String?,
    val targetId: String?,
    val targetLabel: String?,
    val ipAddress: String?,
    val details: String?,
)
