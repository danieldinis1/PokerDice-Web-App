package pt.isel.http.model

data class CreateLobbyInputModel(
    val description: String,
    val numberRounds: Int,
    val maxPlayers: Int,
)
