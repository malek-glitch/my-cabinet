package tn.cabinet.app.appointment.controller

import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import tn.cabinet.app.appointment.dto.AgendaEntry
import tn.cabinet.app.appointment.dto.AppointmentResponse
import tn.cabinet.app.appointment.dto.AppointmentStatusRequest
import tn.cabinet.app.appointment.dto.CreateAppointmentRequest
import tn.cabinet.app.appointment.dto.UpdateAppointmentRequest
import tn.cabinet.app.appointment.service.AppointmentService
import java.time.LocalDate
import java.util.UUID

@RestController
@Tag(name = "Agenda")
class AppointmentController(private val appointments: AppointmentService) {

    /** Appointments between two local days, inclusive (`from=2026-12-07&to=2026-12-13`). */
    @GetMapping("/api/v1/appointments")
    fun agenda(
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate,
    ): List<AgendaEntry> = appointments.agenda(from, to)

    @PostMapping("/api/v1/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Valid @RequestBody request: CreateAppointmentRequest): AgendaEntry = appointments.create(request)

    @PutMapping("/api/v1/appointments/{id}")
    fun update(@PathVariable id: UUID, @Valid @RequestBody request: UpdateAppointmentRequest): AgendaEntry =
        appointments.update(id, request)

    @PutMapping("/api/v1/appointments/{id}/status")
    fun setStatus(@PathVariable id: UUID, @Valid @RequestBody request: AppointmentStatusRequest): AgendaEntry =
        appointments.setStatus(id, request.status!!)

    @DeleteMapping("/api/v1/appointments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable id: UUID) = appointments.delete(id)

    @GetMapping("/api/v1/patients/{patientId}/appointments")
    fun upcoming(@PathVariable patientId: UUID): List<AppointmentResponse> = appointments.upcoming(patientId)
}
