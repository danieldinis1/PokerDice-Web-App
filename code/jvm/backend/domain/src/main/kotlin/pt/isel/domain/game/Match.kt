package pt.isel.domain.game

import pt.isel.domain.User

class Match {
    var players = mutableListOf<Player>()
    private val noRounds = 3
    fun startMatch() {
        if (players.size < 2) throw IllegalArgumentException("Not enough players to start the match")
        val round = Round(players)
        round.startGame(noRounds)
    }

    fun join(player: User) {
        players += Player(player,0)
    }

}