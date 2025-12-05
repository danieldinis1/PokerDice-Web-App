package pt.isel.domain.sse

import java.time.Instant

sealed interface Event {
    data class Message(
        val id: Int,
        val username: String,
        val content: String,
        val channelName: String,
        val channelId: Int,
        val createdAt: String,
    ) : Event

    data class KeepAlive(
        val timestamp: Instant,
    ) : Event

    // Lobby Events
    data class PlayerJoined(
        val lobbyId: Int,
        val playerId: Int,
        val playerUsername: String,
        val currentPlayers: Int,
        val maxPlayers: Int,
        val timestamp: Instant,
    ) : Event

    data class PlayerLeft(
        val lobbyId: Int,
        val playerId: Int,
        val playerUsername: String,
        val currentPlayers: Int,
        val maxPlayers: Int,
        val timestamp: Instant,
    ) : Event

    data class LobbyCreated(
        val lobbyId: Int,
        val lobbyName: String,
        val description: String,
        val maxPlayers: Int,
        val numberRounds: Int,
        val creatorUsername: String,
        val timestamp: Instant,
    ) : Event

    data class LobbyStarted(
        val lobbyId: Int,
        val timestamp: Instant,
    ) : Event

    data class LobbyUpdated(
        val lobbyId: Int,
        val currentPlayers: Int,
        val maxPlayers: Int,
        val isStarted: Boolean,
        val timestamp: Instant,
    ) : Event
}
