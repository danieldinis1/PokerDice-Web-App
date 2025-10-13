package pt.isel.repositoryjdbi

import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.kotlin.mapTo
import pt.isel.domain.Lobby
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
                    number_rounds = :numberRounds, max_players = :maxPlayers 
                WHERE id = :id
                """,
            ).bind("hostId", entity.hostId)
            .bind("description", entity.description)
            .bind("numberRounds", entity.numberRounds)
            .bind("maxPlayers", entity.maxPlayers)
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
            INSERT INTO dbo.lobbies (hostId, description, number_rounds, max_players) 
            VALUES (:hostId, :description, :numberRounds, :maxPlayers)
            """,
            ).bind("hostId", hostId)
                .bind("description", description)
                .bind("numberRounds", numberRounds)
                .bind("maxPlayers", maxPlayers)
                .executeAndReturnGeneratedKeys()
                .mapTo(Int::class.java)
                .one()

        addPlayerToLobby(id, hostId, true)

        return Lobby(id, hostId, description, numberRounds, maxPlayers)
    }

    override fun joinLobby(
        lobbyId: Int,
        playerId: Int,
    ): Boolean {
        return addPlayerToLobby(lobbyId, playerId, false)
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
            false // Em caso de duplicate key ou outro erro
        }
    }
}
