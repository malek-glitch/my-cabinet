package tn.cabinet.app.user.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import tn.cabinet.app.user.model.Role
import tn.cabinet.app.user.model.User
import tn.cabinet.app.user.model.UserSecurityState
import java.util.UUID

interface UserRepository : JpaRepository<User, UUID> {
    fun findByEmail(email: String): User?

    fun existsByRole(role: Role): Boolean

    fun findFirstByRoleOrderByCreatedAtAsc(role: Role): User?

    @Query(
        "select new tn.cabinet.app.user.model.UserSecurityState(u.id, u.enabled, u.securityVersion) " +
            "from User u where u.id = :id",
    )
    fun findSecurityState(id: UUID): UserSecurityState?
}
