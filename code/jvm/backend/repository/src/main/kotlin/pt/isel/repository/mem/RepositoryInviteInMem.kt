package pt.isel.repository.mem

import pt.isel.domain.Invite
import pt.isel.repository.RepositoryInvite
import java.time.Instant
import java.util.concurrent.atomic.AtomicInteger

class RepositoryInviteInMem : RepositoryInvite {
    private val invitesById = mutableMapOf<Int, Invite>()
    private val invitesByCode = mutableMapOf<String, Invite>()
    private val idGenerator = AtomicInteger(1)

    override fun createInvite(
        code: String,
        creatorId: Int,
        createdAt: Instant,
        expiresAt: Instant
    ): Invite {
        if (invitesByCode.containsKey(code))
            throw IllegalArgumentException("Invite code already exists")
        val id = idGenerator.getAndIncrement()
        val invite = Invite(id, code, creatorId, createdAt, expiresAt)
        invitesById[id] = invite
        invitesByCode[code] = invite
        return invite
    }

    override fun findByCode(code: String): Invite? =
        invitesByCode[code]

    override fun deleteByCode(code: String): Boolean {
        val invite = invitesByCode.remove(code) ?: return false
        invitesById.remove(invite.id)
        return true
    }

    override fun findByCreatorId(creatorId: Int): List<Invite> =
        invitesById.values.filter { it.creatorId == creatorId }

    override fun deleteExpired(): Int {
        val now = Instant.now()
        val expired = invitesById.values.filter { it.expiresAt.isBefore(now) }
        expired.forEach {
            invitesById.remove(it.id)
            invitesByCode.remove(it.code)
        }
        return expired.size
    }

    override fun findById(id: Int): Invite? =
        invitesById[id]

    override fun findAll(): List<Invite> =
        invitesById.values.toList()

    override fun save(entity: Invite) {
        invitesById[entity.id] = entity
        invitesByCode[entity.code] = entity
    }

    override fun deleteById(id: Int) {
        val invite = invitesById.remove(id) ?: return
        invitesByCode.remove(invite.code)
    }

    override fun clear() {
        invitesById.clear()
        invitesByCode.clear()
    }
}
