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

    data object PlayerNotInLobby : LobbyError()

    data object LobbyGameInProgress : LobbyError()

    data object InsufficientBalance : LobbyError()
}

@Named
class LobbyService(
    private val trxManager: TransactionManager,
    private val matchService: MatchService,
    private val lobbyEventManager: LobbyEventManager,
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
            val user = trx.repoUsers.findById(hostId)
            if (user == null || user.balance <= 0) {
                return@run failure(LobbyError.InsufficientBalance)
            }
            val lobby = trx.repoLobbies.createLobby(hostId, description, numberRounds, maxPlayers)

            // Notify all users about new lobby
            lobbyEventManager.notifyNewLobby(
                lobbyId = lobby.id,
                lobbyName = "Lobby #${lobby.id}",
                description = lobby.description,
                maxPlayers = lobby.maxPlayers,
                numberRounds = lobby.numberRounds,
                creatorId = hostId,
                creatorUsername = user.username,
            )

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
            val user = trx.repoUsers.findById(playerId)
            if (user == null || user.balance <= 0) {
                return@run failure(LobbyError.InsufficientBalance)
            }
            val lobby =
                trx.repoLobbies.findById(lobbyId)
                    ?: return@run failure(LobbyError.LobbyNotFound)
            if (lobby.isStarted) {
                return@run failure(LobbyError.LobbyGameInProgress)
            }
            if (trx.repoLobbies.isPlayerInLobby(lobbyId, playerId)) {
                return@run failure(LobbyError.PlayerAlreadyInLobby)
            }

            if (verifyStartCondition(lobby)) {
                trx.repoLobbies.joinLobby(lobbyId, playerId)

                // Get all player IDs in lobby before starting
                val lobbyPlayerIds = trx.repoLobbies.getPlayerIdsInLobby(lobbyId)

                // Notify player joined
                lobbyEventManager.notifyPlayerJoined(
                    lobbyId = lobbyId,
                    playerId = playerId,
                    playerUsername = user.username,
                    currentPlayers = lobby.maxPlayers,
                    maxPlayers = lobby.maxPlayers,
                    lobbyPlayerIds = lobbyPlayerIds,
                )

                val matchResult = matchService.createMatch(lobbyId, 1, lobby.numberRounds)

                when (matchResult) {
                    is Success -> {
                        val match = matchResult.value
                        trx.repoLobbies.setMatchId(lobbyId, match.id)
                        trx.repoLobbies.startLobby(lobbyId)

                        // Notify lobby started with matchId
                        lobbyEventManager.notifyLobbyStarted(lobbyId, match.id, lobbyPlayerIds)
                    }
                    is Failure -> {
                        // Match creation failed, but player still joined
                        return@run success(Unit)
                    }
                }

                return@run success(Unit)
            }

            if (lobby.numberOfPlayers >= lobby.maxPlayers) {
                return@run failure(LobbyError.LobbyFull)
            }

            val joined = trx.repoLobbies.joinLobby(lobbyId, playerId)
            if (joined) {
                // Get updated player IDs after join
                val lobbyPlayerIds = trx.repoLobbies.getPlayerIdsInLobby(lobbyId)

                // Notify player joined
                lobbyEventManager.notifyPlayerJoined(
                    lobbyId = lobbyId,
                    playerId = playerId,
                    playerUsername = user.username,
                    currentPlayers = lobby.numberOfPlayers + 1,
                    maxPlayers = lobby.maxPlayers,
                    lobbyPlayerIds = lobbyPlayerIds,
                )

                success(Unit)
            } else {
                failure(LobbyError.PlayerAlreadyInLobby)
            }
        }
    }

    private fun verifyStartCondition(lobby: Lobby): Boolean {
        return lobby.numberOfPlayers + 1 == lobby.maxPlayers
    }

    fun leaveLobby(
        lobbyId: Int,
        playerId: Int,
    ): Either<LobbyError, Unit> {
        return trxManager.run { trx ->
            val lobby =
                trx.repoLobbies.findById(lobbyId)
                    ?: return@run failure(LobbyError.LobbyNotFound)

            if (!trx.repoLobbies.isPlayerInLobby(lobbyId, playerId)) {
                return@run failure(LobbyError.PlayerNotInLobby)
            }

            val user = trx.repoUsers.findById(playerId)
            val username = user?.username ?: "Unknown"

            // Verificar se o player é o host
            val isHost = trx.repoLobbies.isPlayerHost(lobbyId, playerId)

            // Get player IDs before any changes
            val lobbyPlayerIds = trx.repoLobbies.getPlayerIdsInLobby(lobbyId)

            // Se é o host e o lobby não começou, apagar o lobby completamente
            if (isHost && !lobby.isStarted) {
                // Notify all players that player left (lobby will be deleted)
                lobbyEventManager.notifyPlayerLeft(
                    lobbyId = lobbyId,
                    playerId = playerId,
                    playerUsername = username,
                    currentPlayers = 0,
                    maxPlayers = lobby.maxPlayers,
                    lobbyPlayerIds = lobbyPlayerIds,
                )

                // Notify all users that the lobby is deleted
                lobbyEventManager.notifyLobbyDeleted(lobbyId)

                trx.repoLobbies.deleteById(lobbyId)
                return@run success(Unit)
            }

            // Caso contrário, apenas remover o player
            val left = trx.repoLobbies.leaveLobby(lobbyId, playerId)
            if (left) {
                // Get updated player IDs after leave
                val updatedPlayerIds = trx.repoLobbies.getPlayerIdsInLobby(lobbyId)

                // Notify player left
                lobbyEventManager.notifyPlayerLeft(
                    lobbyId = lobbyId,
                    playerId = playerId,
                    playerUsername = username,
                    currentPlayers = lobby.numberOfPlayers - 1,
                    maxPlayers = lobby.maxPlayers,
                    lobbyPlayerIds = updatedPlayerIds,
                )

                success(Unit)
            } else {
                failure(LobbyError.PlayerNotInLobby)
            }
        }
    }
}
