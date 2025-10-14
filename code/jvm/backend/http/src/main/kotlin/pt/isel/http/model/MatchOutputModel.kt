package pt.isel.http.model

data class MatchOutputModel(
    val id: Int,
    val lobbyId: Int,
    val currentRound: Int,
    val maxRounds: Int,
    val winnerId: Int?,
)
