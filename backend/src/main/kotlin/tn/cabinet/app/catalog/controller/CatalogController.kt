package tn.cabinet.app.catalog.controller

import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import tn.cabinet.app.catalog.dto.ActTemplateRequest
import tn.cabinet.app.catalog.dto.ActTemplateResponse
import tn.cabinet.app.catalog.dto.CatalogResponse
import tn.cabinet.app.catalog.dto.MedicineTemplateRequest
import tn.cabinet.app.catalog.dto.MedicineTemplateResponse
import tn.cabinet.app.catalog.dto.PrescriptionKitRequest
import tn.cabinet.app.catalog.dto.PrescriptionKitResponse
import tn.cabinet.app.catalog.service.CatalogService
import java.util.UUID

@RestController
@RequestMapping("/api/v1/catalog")
@Tag(name = "Catalog")
class CatalogController(private val catalog: CatalogService) {

    @GetMapping
    fun all(): CatalogResponse = catalog.all()

    @PostMapping("/acts")
    @ResponseStatus(HttpStatus.CREATED)
    fun createAct(@Valid @RequestBody request: ActTemplateRequest): ActTemplateResponse = catalog.createAct(request)

    @PutMapping("/acts/{id}")
    fun updateAct(@PathVariable id: UUID, @Valid @RequestBody request: ActTemplateRequest): ActTemplateResponse =
        catalog.updateAct(id, request)

    @DeleteMapping("/acts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteAct(@PathVariable id: UUID) = catalog.deleteAct(id)

    @PostMapping("/medicines")
    @ResponseStatus(HttpStatus.CREATED)
    fun createMedicine(@Valid @RequestBody request: MedicineTemplateRequest): MedicineTemplateResponse =
        catalog.createMedicine(request)

    @PutMapping("/medicines/{id}")
    fun updateMedicine(@PathVariable id: UUID, @Valid @RequestBody request: MedicineTemplateRequest): MedicineTemplateResponse =
        catalog.updateMedicine(id, request)

    @DeleteMapping("/medicines/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteMedicine(@PathVariable id: UUID) = catalog.deleteMedicine(id)

    @PostMapping("/kits")
    @ResponseStatus(HttpStatus.CREATED)
    fun createKit(@Valid @RequestBody request: PrescriptionKitRequest): PrescriptionKitResponse = catalog.createKit(request)

    @PutMapping("/kits/{id}")
    fun updateKit(@PathVariable id: UUID, @Valid @RequestBody request: PrescriptionKitRequest): PrescriptionKitResponse =
        catalog.updateKit(id, request)

    @DeleteMapping("/kits/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteKit(@PathVariable id: UUID) = catalog.deleteKit(id)
}
