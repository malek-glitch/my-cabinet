package tn.cabinet.app.patient.controller

import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import tn.cabinet.app.patient.dto.ArchiveRequest
import tn.cabinet.app.patient.dto.PatientRequest
import tn.cabinet.app.patient.dto.PatientResponse
import tn.cabinet.app.patient.dto.PatientSummary
import tn.cabinet.app.patient.service.PatientService
import tn.cabinet.app.shared.security.CurrentUser
import tn.cabinet.app.shared.web.ClientContext
import tn.cabinet.app.shared.web.PageResponse
import tn.cabinet.app.shared.web.Paging
import java.util.UUID

@RestController
@RequestMapping("/api/v1/patients")
@Tag(name = "Patients")
class PatientController(private val patients: PatientService) {

    /** `q` matches every word against the name (accents ignored) and digits against the phone. */
    @GetMapping
    fun search(
        @RequestParam(required = false) q: String?,
        @RequestParam(defaultValue = "false") archived: Boolean,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): PageResponse<PatientSummary> = PageResponse.of(patients.search(q, archived, Paging.of(page, size))) { it }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Valid @RequestBody request: PatientRequest): PatientResponse = patients.create(request)

    @GetMapping("/{id}")
    fun get(@PathVariable id: UUID): PatientResponse = patients.get(id)

    @PutMapping("/{id}")
    fun update(@PathVariable id: UUID, @Valid @RequestBody request: PatientRequest): PatientResponse =
        patients.update(id, request)

    /** Archiving hides a patient from search without deleting their history; `false` restores them. */
    @PutMapping("/{id}/archived")
    fun setArchived(
        user: CurrentUser,
        @PathVariable id: UUID,
        @Valid @RequestBody request: ArchiveRequest,
        ctx: ClientContext,
    ): PatientResponse = patients.setArchived(user, id, request.archived!!, ctx)
}
