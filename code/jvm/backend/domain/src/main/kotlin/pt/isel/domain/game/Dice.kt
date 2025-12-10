package pt.isel.domain.game

enum class Dice(val symbol: String, val value: Int) {
    EMPTY("-", 0),
    NINE("9", 1),
    TEN("10", 2),
    JACK("J", 3),
    QUEEN("Q", 4),
    KING("K", 5),
    ACE("A", 6),
    ;

    override fun toString(): String = symbol

    companion object {
        fun roll(): Dice = entries.random()

        fun fromSymbol(symbol: String): Dice? = Dice.entries.find { it.symbol == symbol }
    }
}
