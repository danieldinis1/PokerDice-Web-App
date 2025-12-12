package pt.isel.http.model

data class LobbyOutputModel(
    val id: Int,
    val hostId: Int,
    val description: String,
    val numberRounds: Int,
    val maxPlayers: Int,
    val numberOfPlayers: Int,
    val isStarted: Boolean,
    val matchId: Int?,
)
