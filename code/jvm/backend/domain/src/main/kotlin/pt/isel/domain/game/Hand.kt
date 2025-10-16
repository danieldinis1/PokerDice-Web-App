package pt.isel.domain.game

class Hand(var dices: Array<Dice>) {
    val rank: Rank
        get() {
            val freq = this.dices.groupingBy { it.value }.eachCount()
            val counts = freq.values
            val straight = isStraight(this.dices)

            return when {
                counts.contains(5) -> Rank.FIVE_OF_A_KIND
                counts.contains(4) -> Rank.FOUR_OF_A_KIND
                counts.contains(3) && counts.contains(2) -> Rank.FULL_HOUSE
                straight -> Rank.STRAIGHT
                counts.contains(3) -> Rank.THREE_OF_A_KIND
                counts.count { it == 2 } == 2 -> Rank.TWO_PAIR
                counts.contains(2) -> Rank.ONE_PAIR
                else -> Rank.BUST
            }
        }

    fun rollHand(dicesToRoll: List<Int>): Array<Dice> {
        for (i in dicesToRoll.indices) {
            if (dicesToRoll[i] == 1) dices[i] = Dice.roll()
        }
        return dices
    }

    private fun isStraight(dice: Array<Dice>): Boolean {
        val values = dice.map { it.value }.sorted()
        for (i in 1 until values.size) {
            if (values[i] != values[i - 1] + 1) return false
        }
        return true
    }
}
