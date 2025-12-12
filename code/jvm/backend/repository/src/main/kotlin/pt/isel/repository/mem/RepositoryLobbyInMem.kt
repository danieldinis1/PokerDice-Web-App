package pt.isel.repository.mem

import pt.isel.domain.Lobby
import pt.isel.domain.User
import pt.isel.repository.RepositoryLobby
import pt.isel.repository.RepositoryUser
import java.util.concurrent.atomic.AtomicInteger

class RepositoryLobbyInMem(
    private val userRepo: RepositoryUser,
) : RepositoryLobby {
    private val lobbies = mutableMapOf<Int, Lobby>()
    private val lobbyPlayers = mutableMapOf<Int, MutableSet<Pair<Int, Boolean>>>()
    private val idGenerator = AtomicInteger(1)

    override fun createLobby(
        hostId: Int,
        description: String,
        numberRounds: Int,
        maxPlayers: Int,
    ): Lobby {
        val id = idGenerator.getAndIncrement()
        val lobby =
            Lobby(
                id = id,
                hostId = hostId,
                description = description,
                numberRounds = numberRounds,
                maxPlayers = maxPlayers,
                numberOfPlayers = 1,
                isStarted = false,
            )
        lobbies[id] = lobby
        lobbyPlayers[id] = mutableSetOf(hostId to true)
        return lobby
    }

    override fun joinLobby(
        lobbyId: Int,
        playerId: Int,
    ): Boolean {
        val lobby = lobbies[lobbyId] ?: return false
        val players = lobbyPlayers[lobbyId] ?: return false
        if (players.any { it.first == playerId }) return false
        if (lobby.numberOfPlayers >= lobby.maxPlayers) return false
        players.add(playerId to false)
        lobbies[lobbyId] = lobby.copy(numberOfPlayers = players.size)
        return true
    }

    override fun leaveLobby(
        lobbyId: Int,
        playerId: Int,
    ): Boolean {
        val players = lobbyPlayers[lobbyId] ?: return false
        val removed = players.removeIf { it.first == playerId }
        lobbies[lobbyId]?.let {
            lobbies[lobbyId] = it.copy(numberOfPlayers = players.size)
        }
        return removed
    }

    override fun getLobbyPlayerCount(lobbyId: Int): Int = lobbyPlayers[lobbyId]?.size ?: 0

    override fun isPlayerInLobby(
        lobbyId: Int,
        playerId: Int,
    ): Boolean = lobbyPlayers[lobbyId]?.any { it.first == playerId } ?: false

    override fun addPlayerToLobby(
        lobbyId: Int,
        playerId: Int,
        isHost: Boolean,
    ): Boolean {
        val players = lobbyPlayers[lobbyId] ?: return false
        if (players.any { it.first == playerId }) return false
        players.add(playerId to isHost)
        lobbies[lobbyId]?.let {
            lobbies[lobbyId] = it.copy(numberOfPlayers = players.size)
        }
        return true
    }

    override fun isPlayerHost(
        lobbyId: Int,
        playerId: Int,
    ): Boolean = lobbyPlayers[lobbyId]?.any { it.first == playerId && it.second } ?: false

    override fun startLobby(lobbyId: Int): Boolean {
        val lobby = lobbies[lobbyId] ?: return false
        if (lobby.isStarted) return false
        lobbies[lobbyId] = lobby.copy(isStarted = true)
        return true
    }

    override fun setMatchId(
        lobbyId: Int,
        matchId: Int,
    ): Boolean {
        val lobby = lobbies[lobbyId] ?: return false
        lobbies[lobbyId] = lobby.copy(matchId = matchId)
        return true
    }

    override fun incrementPlayerCount(lobbyId: Int) {
        lobbies[lobbyId]?.let {
            lobbies[lobbyId] = it.copy(numberOfPlayers = it.numberOfPlayers + 1)
        }
    }

    override fun decrementPlayerCount(lobbyId: Int) {
        lobbies[lobbyId]?.let {
            lobbies[lobbyId] = it.copy(numberOfPlayers = (it.numberOfPlayers - 1).coerceAtLeast(0))
        }
    }

    override fun getPlayersInLobby(lobbyId: Int): List<User> {
        // Return actual users from the user repository
        return lobbyPlayers[lobbyId]?.mapNotNull { (playerId, _) ->
            userRepo.findById(playerId)
        } ?: emptyList()
    }

    override fun findById(id: Int): Lobby? = lobbies[id]

    override fun findAll(): List<Lobby> = lobbies.values.toList()

    override fun save(entity: Lobby) {
        lobbies[entity.id] = entity
    }

    override fun deleteById(id: Int) {
        lobbies.remove(id)
        lobbyPlayers.remove(id)
    }

    override fun clear() {
        lobbies.clear()
        lobbyPlayers.clear()
    }
}
