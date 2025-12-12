package pt.isel.domain

data class Lobby(
    val id: Int,
    val hostId: Int,
    val description: String,
    val numberRounds: Int,
    val maxPlayers: Int,
    val numberOfPlayers: Int,
    val isStarted: Boolean,
    val matchId: Int? = null,
)
