package pt.isel.domain.game

import pt.isel.domain.User

data class Player(val player: User, val bet: Int, val isHost: Boolean) {
    val id: Int = player.id
    val lobbyId = 0
    val isReady = false
    val hand =
        Hand(
            arrayOf(Dice.NINE, Dice.NINE, Dice.NINE, Dice.NINE, Dice.NINE),
            mutableListOf(Hold.ROLL, Hold.ROLL, Hold.ROLL, Hold.ROLL, Hold.ROLL),
        )

    fun roundRoll() {
        var rollNumber = 0
        while (rollNumber < MAX_ROLLS) {
            hand.rollHand()
            rollNumber++
            hand.hold = updateHold()
        }
    }

    // This function should be updated to get user input
    private fun updateHold(): List<Hold> {
        return listOf(Hold.ROLL, Hold.ROLL, Hold.ROLL, Hold.ROLL, Hold.ROLL)
    }
}
