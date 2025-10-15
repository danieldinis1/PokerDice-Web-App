package pt.isel.domain.game

// Database entity for rounds
data class Round(
    val id: Int,
    val matchId: Int,
    val roundNumber: Int,
    val totalTurns: Int,
    val turnsPlayed: Int = 0,
    val winner: Int? = null,
    val bet: Int = 0,
    val isFinished: Boolean = false,
    val playerTurn: String,
)

// Game logic class for playing rounds
class GameRound(private var activePlayers: List<Player>, val currentRound: Int) {
    private var pot = activePlayers.sumOf { it.bet }
    var winner: Player? = null

    fun play(): Player {
        val scores = mutableMapOf<Player, Rank>()
        for (player in activePlayers) {
            player.roundRoll()
            scores[player] = player.hand.rank
            println(
                "Player ${player.player.username} has a hand of ${player.hand.dices.joinToString(", ")} with a rank of ${player.hand.rank}",
            )
        }
        return determineRoundWinner(scores)
    }

    // Change to compare if there is a tie and split the pot
    private fun determineRoundWinner(scores: MutableMap<Player, Rank>): Player {
        val winner = scores.maxBy { it.value.value }.key
        println("Player ${winner.player.username} has won the round with ${winner.hand.rank.name} and received $pot")
        rewardWinnings(winner)
        return winner
    }

    private fun rewardWinnings(winner: Player) {
        winner.player.balance += pot
        pot = 0
    }
}
