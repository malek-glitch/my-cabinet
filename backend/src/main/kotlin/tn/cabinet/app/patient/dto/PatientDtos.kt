package tn.cabinet.app.patient.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Past
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** One row of the patient list or search results. */
data class PatientSummary(
    val id: UUID,
    val lastName: String,
    val firstName: String,
    val birthDate: LocalDate?,
    val phone: String?,
    /** True when observations are filled in: the list flags these patients. */
    val hasObservations: Boolean,
    val archived: Boolean,
)

data class PatientResponse(
    val id: UUID,
    val lastName: String,
    val firstName: String,
    val birthDate: LocalDate?,
    val phone: String?,
    val observations: String,
    val archived: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
    /** Send it back on update: a stale version gets 409 `conflict.stale` instead of overwriting another edit. */
    val version: Long,
)

data class PatientRequest(
    @field:NotBlank @field:Size(max = 100)
    val lastName: String = "",
    @field:NotBlank @field:Size(max = 100)
    val firstName: String = "",
    @field:Past
    val birthDate: LocalDate? = null,
    @field:Size(max = 30)
    @field:Pattern(regexp = "^[0-9 +().-]*$", message = "must contain only digits, spaces and + ( ) . -")
    val phone: String? = null,
    @field:Size(max = 5000)
    val observations: String = "",
    /** Required on update, ignored on create. */
    val version: Long? = null,
)

data class ArchiveRequest(
    @field:NotNull
    val archived: Boolean? = null,
)
