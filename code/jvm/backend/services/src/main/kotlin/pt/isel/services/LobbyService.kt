package pt.isel.services

import jakarta.inject.Named
import pt.isel.domain.Lobby
import pt.isel.repository.TransactionManager

sealed class LobbyError {
    data object InvalidNumberOfRounds : LobbyError()

    data object InvalidMaxPlayers : LobbyError()
}

@Named
class LobbyService(
    private val trxManager: TransactionManager,
) {
    fun createLobby(
        hostId: Int,
        description: String,
        numberRounds: Int,
        maxPlayers: Int,
    ): Either<LobbyError, Lobby> {
        if (numberRounds <= 0) {
            return failure(LobbyError.InvalidNumberOfRounds)
        }
        if (maxPlayers < 2 || maxPlayers > 6) {
            return failure(LobbyError.InvalidMaxPlayers)
        }

        return trxManager.run { trx ->
            val lobby = trx.repoLobbies.createLobby(hostId, description, numberRounds, maxPlayers)
            success(lobby)
        }
    }

    fun getLobbyById(id: Int): Lobby? {
        return trxManager.run { trx ->
            trx.repoLobbies.findById(id)
        }
    }

    fun getAllLobbies(): List<Lobby> {
        return trxManager.run { trx ->
            trx.repoLobbies.findAll()
        }
    }
}
