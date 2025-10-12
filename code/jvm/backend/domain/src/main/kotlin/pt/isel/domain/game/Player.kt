package pt.isel.domain.game

import pt.isel.domain.User

data class Player ( val user: User,val bet : Int){
    val hand = Hand(emptyArray<Dice>(),listOf(Hold.HOLD,Hold.HOLD,Hold.HOLD,Hold.HOLD,Hold.HOLD))
}
