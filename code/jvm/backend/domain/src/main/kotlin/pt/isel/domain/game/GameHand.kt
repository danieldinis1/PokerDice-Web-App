package pt.isel.domain.game

data class GameHand(
    val id: Int,
    val matchId: Int,
    val roundNumber: Int,
    val playerId: Int,
    val handType: String,
    val handRank: Int,
    val rollsRemaining: Int,
)
