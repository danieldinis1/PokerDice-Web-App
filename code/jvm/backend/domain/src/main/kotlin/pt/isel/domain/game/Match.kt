package pt.isel.domain.game

import pt.isel.domain.User

data class Match(
    val id: Int,
    val lobbyId: Int,
    var currentRound: Int = 1,
    val maxRounds: Int,
    var players: MutableList<Player> = mutableListOf(),
) {
    var winnerId: Int? = null

    fun startMatch() {
        if (players.size < 2) {
            throw IllegalArgumentException("Not enough players to start the match")
        } else {
            val firstRound = GameRound(players, 1)
            playRounds(firstRound, maxRounds)
        }
    }

    private fun playRounds(
        firstRound: GameRound,
        maxRounds: Int,
    ) {
        var roundNumber = 1
        var currentRound = firstRound
        while (players.size > 1 && roundNumber <= maxRounds) {
            payAnte()
            val roundWinner = currentRound.play()
            println("Player ${roundWinner.player.username} has won the round")
            roundNumber++
            changePlayingOrder()
            currentRound = GameRound(players, roundNumber)
        }
        winnerId = getMatchWinner()
        println("Player $winnerId has won the match")
    }

    private fun getMatchWinner(): Int {
        return players.maxBy { it.player.balance }.id
    }

    private fun changePlayingOrder() {
        val temp = players.take(1)
        players = (players.drop(1) + temp).toMutableList()
    }

    fun join(
        player: User,
        bet: Int,
    ) {
        players += Player(player, bet, false)
    }

    private fun payAnte() {
        for (player in players) {
            if (player.player.balance - player.bet >= 0) {
                player.player.balance -= player.bet
                println(
                    "Player ${player.player.username} has bet ${player.bet} and has a " +
                        "balance of ${player.player.balance - player.bet}",
                )
            } else {
                print(
                    "Player ${player.player.username} does not have enough balance to bet " +
                        "${player.bet} and has been removed from the game",
                )
                players.filter { it.player.username != player.player.username }
            }
        }
    }
}

/*
create table dbo.MATCHES(
    id serial primary key,
    lobbyId integer references dbo.LOBBIES(id) on delete cascade not null,
    current_round integer not null,
    winnerId integer references dbo.USERS(id) on delete cascade
);
 */
