package pt.isel.services

import jakarta.inject.Named
import pt.isel.domain.Invite
import pt.isel.repository.TransactionManager
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.*

sealed class InviteError {
    data object InviteNotFound : InviteError()

    data object InviteExpired : InviteError()

    data object InviteCodeAlreadyExists : InviteError()
}

@Named
class InviteService(
    private val trxManager: TransactionManager,
) {
    fun createInvite(creatorId: Int): Either<InviteError, Invite> {
        return trxManager.run { trx ->
            // Generate unique code
            val code = generateInviteCode()

            // Set expiration to 7 days from now
            val expiresAt = Instant.now().plus(7, ChronoUnit.DAYS)

            try {
                val invite = trx.repoInvites.createInvite(code, creatorId, expiresAt)
                success(invite)
            } catch (e: Exception) {
                // In case of unique constraint violation
                failure(InviteError.InviteCodeAlreadyExists)
            }
        }
    }

    fun validateAndConsumeInvite(code: String): Either<InviteError, Unit> {
        return trxManager.run { trx ->
            val invite =
                trx.repoInvites.findByCode(code)
                    ?: return@run failure(InviteError.InviteNotFound)

            // Check if expired
            if (Instant.now().isAfter(invite.expiresAt)) {
                // Delete expired invite
                trx.repoInvites.deleteByCode(code)
                return@run failure(InviteError.InviteExpired)
            }

            // Consume the invite (delete it)
            trx.repoInvites.deleteByCode(code)
            success(Unit)
        }
    }

    fun getInvitesByCreator(creatorId: Int): List<Invite> {
        return trxManager.run { trx ->
            trx.repoInvites.findByCreatorId(creatorId)
        }
    }

    fun cleanupExpiredInvites(): Int {
        return trxManager.run { trx ->
            trx.repoInvites.deleteExpired()
        }
    }

    private fun generateInviteCode(): String {
        return "INV-${UUID.randomUUID().toString().substring(0, 8).uppercase()}"
    }
}
