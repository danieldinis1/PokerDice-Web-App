package pt.isel.domain.sse

import java.time.Instant

sealed interface Event {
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
        val creatorId: Int,
        val creatorUsername: String,
        val timestamp: Instant,
    ) : Event

    data class LobbyStarted(
        val lobbyId: Int,
        val matchId: Int,
        val timestamp: Instant,
    ) : Event

    data class LobbyUpdated(
        val lobbyId: Int,
        val currentPlayers: Int,
        val maxPlayers: Int,
        val isStarted: Boolean,
        val timestamp: Instant,
    ) : Event

    // Match Events
    data class MatchStarted(
        val matchId: Int,
        val lobbyId: Int,
        val maxRounds: Int,
        val players: List<Int>,
        val startPlayerId: Int,
        val timestamp: Instant,
    ) : Event

    data class MatchEnded(
        val matchId: Int,
        val lobbyId: Int,
        val winnerId: Int?,
        val timestamp: Instant,
    ) : Event

    data class RoundStarted(
        val matchId: Int,
        val roundNumber: Int,
        val startPlayerId: Int,
        val currentPlayers: List<Int>,
        val timestamp: Instant,
    ) : Event

    data class ChangeTurnPlayer(
        val matchId: Int,
        val roundNumber: Int,
        val nextPlayerId: Int,
        val timestamp: Instant,
    ) : Event

    data class RoundEnded(
        val matchId: Int,
        val roundNumber: Int,
        val roundWinnerId: Int,
        val timestamp: Instant,
    ) : Event

    data class PlayerLeave(
        val matchId: Int,
        val playerId: Int,
        val timestamp: Instant,
    ) : Event

    data class PlaceBet(
        val matchId: Int,
        val playerId: Int,
        val betAmount: Int,
        val timestamp: Instant,
    ) : Event

    data class UpdatePlayerBalance(
        val matchId: Int,
        val playerId: Int,
        val oldBalance: Int,
        val newBalance: Int,
        val timestamp: Instant,
    ) : Event

    data class DiceRolled(
        val matchId: Int,
        val playerId: Int,
        val diceValues: List<String>,
        val rollsRemaining: Int,
        val handRank: Int,
        val timestamp: Instant,
    ) : Event

    data class TurnSkipped(
        val matchId: Int,
        val playerId: Int,
        val timestamp: Instant,
    ) : Event
}
