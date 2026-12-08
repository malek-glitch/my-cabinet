package tn.cabinet.app.auth.repository

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import tn.cabinet.app.auth.model.RefreshToken
import tn.cabinet.app.auth.model.UserSession
import java.time.Instant
import java.util.UUID

interface UserSessionRepository : JpaRepository<UserSession, UUID> {
    fun findByUserIdAndRevokedAtIsNullAndExpiresAtAfterOrderByLastUsedAtDesc(userId: UUID, now: Instant): List<UserSession>

    fun countByRevokedAtIsNullAndExpiresAtAfter(now: Instant): Long

    fun countByUserIdAndRevokedAtIsNullAndExpiresAtAfter(userId: UUID, now: Instant): Long

    fun findByUserIdAndRevokedAtIsNull(userId: UUID): List<UserSession>

    /** Refresh tokens go with their session (ON DELETE CASCADE). */
    @Modifying
    @Query("delete from UserSession s where s.expiresAt < :before or s.revokedAt < :before")
    fun deleteStale(before: Instant): Int
}

interface RefreshTokenRepository : JpaRepository<RefreshToken, UUID> {
    /** Row lock so two simultaneous refreshes with the same token are serialised. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    fun findByTokenHash(tokenHash: String): RefreshToken?
}
