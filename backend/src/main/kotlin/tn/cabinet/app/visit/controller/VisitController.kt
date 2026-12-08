package tn.cabinet.app.visit.controller

import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import tn.cabinet.app.shared.security.CurrentUser
import tn.cabinet.app.shared.web.ClientContext
import tn.cabinet.app.visit.dto.VisitDetail
import tn.cabinet.app.visit.dto.VisitRequest
import tn.cabinet.app.visit.dto.VisitResponse
import tn.cabinet.app.visit.service.VisitService
import java.util.UUID

@RestController
@Tag(name = "Visits")
class VisitController(private val visits: VisitService) {

    /** A patient's sessions, newest first. */
    @GetMapping("/api/v1/patients/{patientId}/visits")
    fun list(@PathVariable patientId: UUID): List<VisitResponse> = visits.listForPatient(patientId)

    /** Saves a session with its acts, prescription and next appointment in one go. */
    @PostMapping("/api/v1/patients/{patientId}/visits")
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@PathVariable patientId: UUID, @Valid @RequestBody request: VisitRequest): VisitDetail =
        visits.create(patientId, request)

    @GetMapping("/api/v1/visits/{id}")
    fun get(@PathVariable id: UUID): VisitDetail = visits.get(id)

    @PutMapping("/api/v1/visits/{id}")
    fun update(@PathVariable id: UUID, @Valid @RequestBody request: VisitRequest): VisitDetail = visits.update(id, request)

    @DeleteMapping("/api/v1/visits/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(user: CurrentUser, @PathVariable id: UUID, ctx: ClientContext) = visits.delete(user, id, ctx)

    @PostMapping("/api/v1/visits/{id}/prescription/printed")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun markPrinted(user: CurrentUser, @PathVariable id: UUID, ctx: ClientContext) = visits.markPrinted(user, id, ctx)
}
