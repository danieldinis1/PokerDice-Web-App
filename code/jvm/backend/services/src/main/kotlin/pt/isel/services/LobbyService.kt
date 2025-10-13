package pt.isel.services

import jakarta.inject.Named
import pt.isel.domain.Lobby
import pt.isel.repository.TransactionManager

sealed class LobbyError {
    data object InvalidNumberOfRounds : LobbyError()

    data object InvalidMaxPlayers : LobbyError()

    data object LobbyNotFound : LobbyError()

    data object LobbyFull : LobbyError()

    data object PlayerAlreadyInLobby : LobbyError()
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

    fun joinLobby(
        lobbyId: Int,
        playerId: Int,
    ): Either<LobbyError, Unit> {
        return trxManager.run { trx ->
            val lobby =
                trx.repoLobbies.findById(lobbyId)
                    ?: return@run failure(LobbyError.LobbyNotFound)

            if (trx.repoLobbies.isPlayerInLobby(lobbyId, playerId)) {
                return@run failure(LobbyError.PlayerAlreadyInLobby)
            }

            val currentPlayerCount = trx.repoLobbies.getLobbyPlayerCount(lobbyId)
            if (currentPlayerCount >= lobby.maxPlayers) {
                return@run failure(LobbyError.LobbyFull)
            }

            val joined = trx.repoLobbies.joinLobby(lobbyId, playerId)
            if (joined) {
                success(Unit)
            } else {
                failure(LobbyError.PlayerAlreadyInLobby) 
            }
        }
    }
}
