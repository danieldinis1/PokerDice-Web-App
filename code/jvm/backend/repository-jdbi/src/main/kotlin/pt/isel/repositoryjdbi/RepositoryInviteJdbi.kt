package pt.isel.repositoryjdbi

import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.kotlin.mapTo
import pt.isel.domain.Invite
import pt.isel.repository.RepositoryInvite
import java.time.Instant

class RepositoryInviteJdbi(private val handle: Handle) : RepositoryInvite {
    override fun findById(id: Int): Invite? =
        handle.createQuery("SELECT * FROM dbo.invites WHERE id = :id")
            .bind("id", id)
            .mapTo(Invite::class.java)
            .singleOrNull()

    override fun findAll(): List<Invite> =
        handle.createQuery("SELECT * FROM dbo.invites ORDER BY created_at DESC")
            .mapTo(Invite::class.java)
            .list()

    override fun save(entity: Invite) {
        handle.createUpdate(
            """
            UPDATE dbo.invites 
            SET code = :code, creatorId = :creatorId, created_at = :createdAt, expires_at = :expiresAt
            WHERE id = :id
            """,
        ).bind("code", entity.code)
            .bind("creatorId", entity.creatorId)
            .bind("createdAt", entity.createdAt)
            .bind("expiresAt", entity.expiresAt)
            .bind("id", entity.id)
            .execute()
    }

    override fun deleteById(id: Int) {
        handle.createUpdate("DELETE FROM dbo.invites WHERE id = :id")
            .bind("id", id)
            .execute()
    }

    override fun clear() {
        handle.createUpdate("DELETE FROM dbo.invites").execute()
    }

    override fun createInvite(
        code: String,
        creatorId: Int,
        createdAt: Instant,
        expiresAt: Instant,
    ): Invite {
        val id =
            handle.createUpdate(
                """
            INSERT INTO dbo.invites (code, creatorId, created_at, expires_at) 
            VALUES (:code, :creatorId, :createdAt, :expiresAt)
            """,
            ).bind("code", code)
                .bind("creatorId", creatorId)
                .bind("createdAt", createdAt)
                .bind("expiresAt", expiresAt)
                .executeAndReturnGeneratedKeys()
                .mapTo(Int::class.java)
                .one()

        return Invite(id, code, creatorId, createdAt, expiresAt)
    }

    override fun findByCode(code: String): Invite? =
        handle.createQuery("SELECT * FROM dbo.invites WHERE code = :code")
            .bind("code", code)
            .mapTo(Invite::class.java)
            .singleOrNull()

    override fun deleteByCode(code: String): Boolean =
        handle.createUpdate("DELETE FROM dbo.invites WHERE code = :code")
            .bind("code", code)
            .execute() > 0

    override fun findByCreatorId(creatorId: Int): List<Invite> =
        handle.createQuery("SELECT * FROM dbo.invites WHERE creatorId = :creatorId ORDER BY created_at DESC")
            .bind("creatorId", creatorId)
            .mapTo(Invite::class.java)
            .list()

    override fun deleteExpired(): Int =
        handle.createUpdate("DELETE FROM dbo.invites WHERE expires_at < NOW()")
            .execute()
}
