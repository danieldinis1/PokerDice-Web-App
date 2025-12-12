package pt.isel.repositoryjdbi

import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.kotlin.mapTo
import pt.isel.domain.Lobby
import pt.isel.domain.User
import pt.isel.repository.RepositoryLobby

class RepositoryLobbyJdbi(private val handle: Handle) : RepositoryLobby {
    override fun findById(id: Int): Lobby? =
        handle.createQuery("SELECT * FROM dbo.lobbies WHERE id = :id")
            .bind("id", id)
            .mapTo<Lobby>()
            .singleOrNull()

    override fun findAll(): List<Lobby> =
        handle.createQuery("SELECT * FROM dbo.lobbies")
            .mapTo<Lobby>()
            .list()

    override fun save(entity: Lobby) {
        handle
            .createUpdate(
                """
                UPDATE dbo.lobbies 
                SET hostId = :hostId, description = :description, 
                    number_rounds = :numberRounds, max_players = :maxPlayers,
                    number_of_players = :numberOfPlayers, is_started = :isStarted,
                    match_id = :matchId
                WHERE id = :id
                """,
            ).bind("hostId", entity.hostId)
            .bind("description", entity.description)
            .bind("numberRounds", entity.numberRounds)
            .bind("maxPlayers", entity.maxPlayers)
            .bind("numberOfPlayers", entity.numberOfPlayers)
            .bind("isStarted", entity.isStarted)
            .bind("matchId", entity.matchId)
            .bind("id", entity.id)
            .execute()
    }

    override fun deleteById(id: Int) {
        handle
            .createUpdate("DELETE FROM dbo.lobbies WHERE id = :id")
            .bind("id", id)
            .execute()
    }

    override fun clear() {
        handle.createUpdate("DELETE FROM dbo.lobbies").execute()
    }

    override fun createLobby(
        hostId: Int,
        description: String,
        numberRounds: Int,
        maxPlayers: Int,
    ): Lobby {
        val id =
            handle.createUpdate(
                """
            INSERT INTO dbo.lobbies (hostId, description, number_rounds, max_players, number_of_players, is_started, match_id) 
            VALUES (:hostId, :description, :numberRounds, :maxPlayers, 1, false, null)
            """,
            ).bind("hostId", hostId)
                .bind("description", description)
                .bind("numberRounds", numberRounds)
                .bind("maxPlayers", maxPlayers)
                .executeAndReturnGeneratedKeys()
                .mapTo(Int::class.java)
                .one()

        // Add the host as a player
        addPlayerToLobby(id, hostId, true)

        return Lobby(id, hostId, description, numberRounds, maxPlayers, 1, false, null)
    }

    override fun joinLobby(
        lobbyId: Int,
        playerId: Int,
    ): Boolean {
        val success = addPlayerToLobby(lobbyId, playerId, false)
        if (success) {
            incrementPlayerCount(lobbyId)
        }
        return success
    }

    override fun leaveLobby(
        lobbyId: Int,
        playerId: Int,
    ): Boolean {
        val success = removePlayerFromLobby(lobbyId, playerId)
        if (success) {
            decrementPlayerCount(lobbyId)
        }
        return success
    }

    override fun getLobbyPlayerCount(lobbyId: Int): Int {
        return handle.createQuery(
            "SELECT COUNT(*) FROM dbo.lobby_players WHERE lobbyId = :lobbyId",
        ).bind("lobbyId", lobbyId)
            .mapTo(Int::class.java)
            .one()
    }

    override fun isPlayerInLobby(
        lobbyId: Int,
        playerId: Int,
    ): Boolean {
        return handle.createQuery(
            "SELECT COUNT(*) FROM dbo.lobby_players WHERE lobbyId = :lobbyId AND player = :playerId",
        ).bind("lobbyId", lobbyId)
            .bind("playerId", playerId)
            .mapTo(Int::class.java)
            .one() > 0
    }

    override fun addPlayerToLobby(
        lobbyId: Int,
        playerId: Int,
        isHost: Boolean,
    ): Boolean {
        return try {
            handle.createUpdate(
                """
                INSERT INTO dbo.lobby_players (lobbyId, player, is_host, is_ready) 
                VALUES (:lobbyId, :playerId, :isHost, false)
                """,
            ).bind("lobbyId", lobbyId)
                .bind("playerId", playerId)
                .bind("isHost", isHost)
                .execute() > 0
        } catch (e: Exception) {
            false
        }
    }

    private fun removePlayerFromLobby(
        lobbyId: Int,
        playerId: Int,
    ): Boolean {
        return handle.createUpdate(
            "DELETE FROM dbo.lobby_players WHERE lobbyId = :lobbyId AND player = :playerId",
        ).bind("lobbyId", lobbyId)
            .bind("playerId", playerId)
            .execute() > 0
    }

    override fun isPlayerHost(
        lobbyId: Int,
        playerId: Int,
    ): Boolean {
        return handle.createQuery(
            "SELECT COUNT(*) FROM dbo.lobby_players WHERE lobbyId = :lobbyId AND player = :playerId AND is_host = true",
        ).bind("lobbyId", lobbyId)
            .bind("playerId", playerId)
            .mapTo(Int::class.java)
            .one() > 0
    }

    override fun startLobby(lobbyId: Int): Boolean {
        return handle.createUpdate(
            "UPDATE dbo.lobbies SET is_started = true WHERE id = :lobbyId",
        ).bind("lobbyId", lobbyId)
            .execute() > 0
    }

    override fun setMatchId(
        lobbyId: Int,
        matchId: Int,
    ): Boolean {
        return handle.createUpdate(
            "UPDATE dbo.lobbies SET match_id = :matchId WHERE id = :lobbyId",
        ).bind("lobbyId", lobbyId)
            .bind("matchId", matchId)
            .execute() > 0
    }

    override fun incrementPlayerCount(lobbyId: Int) {
        handle.createUpdate(
            "UPDATE dbo.lobbies SET number_of_players = number_of_players + 1 WHERE id = :lobbyId",
        ).bind("lobbyId", lobbyId)
            .execute()
    }

    override fun decrementPlayerCount(lobbyId: Int) {
        handle.createUpdate(
            "UPDATE dbo.lobbies SET number_of_players = number_of_players - 1 WHERE id = :lobbyId",
        ).bind("lobbyId", lobbyId)
            .execute()
    }

    override fun getPlayersInLobby(lobbyId: Int): List<User> =
        handle.createQuery(
            """
            SELECT u.* FROM dbo.users u 
            JOIN dbo.lobby_players lp ON u.id = lp.player 
            WHERE lp.lobbyId = :lobbyId
            """,
        ).bind("lobbyId", lobbyId)
            .mapTo(User::class.java)
            .list()
}
