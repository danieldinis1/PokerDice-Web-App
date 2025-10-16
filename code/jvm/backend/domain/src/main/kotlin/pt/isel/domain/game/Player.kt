package pt.isel.domain.game

import pt.isel.domain.User

data class Player(val player: User, val bet: Int, val isHost: Boolean) {
    val id: Int = player.id
    val lobbyId = 0
    val isReady = false
    val hand =
        Hand(
            arrayOf(Dice.NINE, Dice.NINE, Dice.NINE, Dice.NINE, Dice.NINE),
        )

    fun roundRoll() {
        var rollNumber = 0
        while (rollNumber < MAX_ROLLS) {
            hand.rollHand(listOf(1, 0, 1, 0, 1))
            rollNumber++
        }
    }
}
