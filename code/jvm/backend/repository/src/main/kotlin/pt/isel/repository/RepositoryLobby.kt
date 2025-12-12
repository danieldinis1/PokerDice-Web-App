package pt.isel.repository

import pt.isel.domain.Lobby
import pt.isel.domain.User

interface RepositoryLobby : Repository<Lobby> {
    fun createLobby(
        hostId: Int,
        description: String,
        numberRounds: Int,
        maxPlayers: Int,
    ): Lobby

    fun joinLobby(
        lobbyId: Int,
        playerId: Int,
    ): Boolean

    fun leaveLobby(
        lobbyId: Int,
        playerId: Int,
    ): Boolean

    fun getLobbyPlayerCount(lobbyId: Int): Int

    fun isPlayerInLobby(
        lobbyId: Int,
        playerId: Int,
    ): Boolean

    fun addPlayerToLobby(
        lobbyId: Int,
        playerId: Int,
        isHost: Boolean,
    ): Boolean

    fun isPlayerHost(
        lobbyId: Int,
        playerId: Int,
    ): Boolean

    fun startLobby(lobbyId: Int): Boolean

    fun setMatchId(
        lobbyId: Int,
        matchId: Int,
    ): Boolean

    fun incrementPlayerCount(lobbyId: Int)

    fun decrementPlayerCount(lobbyId: Int)

    fun getPlayersInLobby(lobbyId: Int): List<User>

    fun getPlayerIdsInLobby(lobbyId: Int): List<Int> = getPlayersInLobby(lobbyId).map { it.id }
}
