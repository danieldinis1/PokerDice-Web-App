package pt.isel.repository

import pt.isel.domain.game.Round

interface RepositoryRound : Repository<Round> {
    fun createRound(
        matchId: Int,
        roundNumber: Int,
        playerTurn: String,
        bet: Int = 0,
        totalTurns: Int,
    ): Int

    fun findByMatchId(matchId: Int): List<Round>

    fun findByMatchIdAndRoundNumber(
        matchId: Int,
        roundNumber: Int,
    ): Round?

    fun updatePlayerTurn(
        matchId: Int,
        roundNumber: Int,
        playerTurn: String,
    )

    fun markAsFinished(
        matchId: Int,
        roundNumber: Int,
        winnerId: Int,
    )

    fun getWinnerId(
        matchId: Int,
        roundNumber: Int,
    ): Int

    fun getPlayersInMatch(matchId: Int): List<String>

    fun getNextPlayerInTurn(
        matchId: Int,
        currentPlayer: String,
    ): String?

    fun incrementTurnsPlayed(
        matchId: Int,
        roundNumber: Int,
    )

    fun removePlayerFromMatch(
        matchId: Int,
        playerId: Int,
    ): Boolean

    fun updateTotalTurns(
        matchId: Int,
        roundNumber: Int,
        totalTurns: Int,
    )

    fun incrementPlayerCoinsWon(
        matchId: Int,
        playerId: Int,
        amount: Int,
    )

    fun getPlayerWithMostCoinsWon(matchId: Int): Int?
}
