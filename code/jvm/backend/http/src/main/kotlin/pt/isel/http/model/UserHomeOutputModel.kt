package pt.isel.http.model

data class UserHomeOutputModel(
    val username: String,
    val totalBetsPlaced: Int,
    val matchesPlayed: Int,
)
