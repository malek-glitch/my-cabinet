package tn.cabinet.app.admin.controller

import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import tn.cabinet.app.admin.dto.AdminUserDetail
import tn.cabinet.app.admin.dto.AdminUserSummary
import tn.cabinet.app.admin.dto.InviteUserRequest
import tn.cabinet.app.admin.dto.UpdateUserRequest
import tn.cabinet.app.admin.dto.UserStatusFilter
import tn.cabinet.app.admin.service.AdminUserService
import tn.cabinet.app.shared.error.BadRequestException
import tn.cabinet.app.shared.security.CurrentUser
import tn.cabinet.app.shared.web.ClientContext
import tn.cabinet.app.shared.web.PageResponse
import tn.cabinet.app.shared.web.Paging
import tn.cabinet.app.user.model.Role
import java.util.UUID

/** ADMIN only: SecurityConfig restricts every `/api/v1/admin/...` route. */
@RestController
@RequestMapping("/api/v1/admin/users")
@Tag(name = "Admin")
class AdminUserController(private val admin: AdminUserService) {

    @GetMapping
    fun search(
        @RequestParam(required = false) q: String?,
        @RequestParam(required = false) role: Role?,
        @RequestParam(required = false) status: UserStatusFilter?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
        @RequestParam(defaultValue = "createdAt,desc") sort: String,
    ): PageResponse<AdminUserSummary> {
        val result = admin.search(q, role, status, Paging.of(page, size, parseSort(sort)))
        return PageResponse.of(result) { it }
    }

    @GetMapping("/{id}")
    fun get(@PathVariable id: UUID): AdminUserDetail = admin.get(id)

    @PostMapping("/invite")
    @ResponseStatus(HttpStatus.CREATED)
    fun invite(user: CurrentUser, @Valid @RequestBody request: InviteUserRequest, ctx: ClientContext): AdminUserDetail =
        admin.invite(user, request, ctx)

    @PatchMapping("/{id}")
    fun update(user: CurrentUser, @PathVariable id: UUID, @Valid @RequestBody request: UpdateUserRequest, ctx: ClientContext): AdminUserDetail =
        admin.update(user, id, request, ctx)

    @PostMapping("/{id}/revoke-sessions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun revokeSessions(user: CurrentUser, @PathVariable id: UUID, ctx: ClientContext) = admin.revokeSessions(user, id, ctx)

    @PostMapping("/{id}/password-email")
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun sendPasswordEmail(user: CurrentUser, @PathVariable id: UUID, ctx: ClientContext) = admin.sendPasswordEmail(user, id, ctx)

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(user: CurrentUser, @PathVariable id: UUID, ctx: ClientContext) = admin.delete(user, id, ctx)

    private fun parseSort(sort: String): Sort {
        val (field, direction) = sort.split(",").let { it[0] to it.getOrElse(1) { "asc" } }
        if (field !in SORTABLE) throw BadRequestException("request.invalid_sort", "Cannot sort by '$field'")
        return Sort.by(if (direction.equals("desc", true)) Sort.Direction.DESC else Sort.Direction.ASC, field)
    }

    private companion object {
        val SORTABLE = setOf("createdAt", "email", "fullName", "lastLoginAt", "role")
    }
}
