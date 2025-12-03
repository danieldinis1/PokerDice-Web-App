package pt.isel.http.model

data class UserHomeOutputModel(
    val id: Int,
    val username: String,
    val balance: Int,
    val totalBetsPlaced: Int,
    val matchesPlayed: Int,
)
