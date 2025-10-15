package pt.isel.http.model

data class CreateMatchInputModel(
    val lobbyId: Int,
    val currentRound: Int,
    val maxRounds: Int,
)
