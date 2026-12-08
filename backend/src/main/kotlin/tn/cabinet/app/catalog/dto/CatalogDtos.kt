package tn.cabinet.app.catalog.dto

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import tn.cabinet.app.visit.dto.PrescriptionLine
import java.util.UUID

/** Letters and digits only, so a shortcut is one word that Tab can expand. */
private const val SHORTCUT = "^[\\p{L}\\p{N}]*$"

data class ActTemplateResponse(val id: UUID, val label: String, val shortcut: String?, val usageCount: Int)

data class MedicineTemplateResponse(
    val id: UUID,
    val name: String,
    val defaultDosage: String,
    val defaultDuration: String,
    val shortcut: String?,
    val usageCount: Int,
)

data class KitItemResponse(val medicine: String, val dosage: String, val duration: String)

data class PrescriptionKitResponse(val id: UUID, val name: String, val shortcut: String?, val items: List<KitItemResponse>)

/** The whole catalog, loaded once by the app and searched in the browser (no request per keystroke). */
data class CatalogResponse(
    val acts: List<ActTemplateResponse>,
    val medicines: List<MedicineTemplateResponse>,
    val kits: List<PrescriptionKitResponse>,
)

data class ActTemplateRequest(
    @field:NotBlank @field:Size(max = 300)
    val label: String = "",
    @field:Size(max = 20) @field:Pattern(regexp = SHORTCUT, message = "must be letters and digits only")
    val shortcut: String? = null,
)

data class MedicineTemplateRequest(
    @field:NotBlank @field:Size(max = 200)
    val name: String = "",
    @field:Size(max = 200)
    val defaultDosage: String = "",
    @field:Size(max = 100)
    val defaultDuration: String = "",
    @field:Size(max = 20) @field:Pattern(regexp = SHORTCUT, message = "must be letters and digits only")
    val shortcut: String? = null,
)

data class PrescriptionKitRequest(
    @field:NotBlank @field:Size(max = 100)
    val name: String = "",
    @field:Size(max = 20) @field:Pattern(regexp = SHORTCUT, message = "must be letters and digits only")
    val shortcut: String? = null,
    @field:Valid @field:Size(min = 1, max = 15)
    val items: List<PrescriptionLine> = emptyList(),
)
