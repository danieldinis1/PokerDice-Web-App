package pt.isel.repository

import pt.isel.domain.game.Round

interface RepositoryRound : Repository<Round> {
    fun createRound(
        matchId: Int,
        roundNumber: Int,
        playerTurn: String,
        bet: Int = 0,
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
}
