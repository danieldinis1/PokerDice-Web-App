package pt.isel.domain.game


class Round(private var activePlayers: List<Player>) {
    private var pot = activePlayers.sumOf { it.bet }

    fun startGame(roundNumber:Int){
        var currentRound = 1
        while(activePlayers.size > 1 && currentRound <= roundNumber) {
            play()
            changePlayingOrder()
            currentRound++
        }

    }

    private fun play(){
        val scores = mutableMapOf<Player,Rank>()
        pay(activePlayers)
        for (player in activePlayers){
            player.hand.rollHand()
            player.hand.hold = updateHold()
            val currentRank = getHandRank(player)
            scores[player] = currentRank
            println("Player ${player.user.username} has a hand of ${player.hand.dices.joinToString(", ")} with a rank of $currentRank")
        }
        determineRoundWinner(scores)
    }
    private fun determineRoundWinner(scores: MutableMap<Player, Rank>){
        val winner = scores.maxBy{ it.value.value }.key
        println("Player ${winner.user.username} has won the round with ${winner.hand.rank.name} and received $pot")
        rewardWinnings(winner)
    }
    private fun pay(activePlayers: List<Player>){
        for (player in activePlayers){
            if(player.user.balance-player.bet < 0) player.user.balance-player.bet
            else{
                println("Player ${player.user.username} has bet ${player.bet} and has a balance of ${player.user.balance - player.bet}")
                activePlayers.filter { it.user.username != player.user.username}
            }
        }
    }

    private fun changePlayingOrder(){
        val temp = activePlayers.take(1)
        activePlayers = activePlayers.drop(1) + temp
    }
    private fun updateHold():List<Hold>{
        TODO()
    }
    private fun getHandRank(player: Player):Rank{
        return player.hand.rank
    }

    private fun rewardWinnings(winner: Player){
        winner.user.balance += pot
        pot = 0
    }
}