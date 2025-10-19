package pt.isel.repository

import pt.isel.domain.Invite

interface RepositoryInvite : Repository<Invite> {
    fun createInvite(
        code: String,
        creatorId: Int,
        createdAt: java.time.Instant,
        expiresAt: java.time.Instant,
    ): Invite

    fun findByCode(code: String): Invite?

    fun deleteByCode(code: String): Boolean

    fun findByCreatorId(creatorId: Int): List<Invite>

    fun deleteExpired(): Int
}
