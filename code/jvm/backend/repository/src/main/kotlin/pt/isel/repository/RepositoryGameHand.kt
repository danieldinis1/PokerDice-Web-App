package pt.isel.repository

import pt.isel.domain.game.GameHand

interface RepositoryGameHand {
    fun createHand(
        matchId: Int,
        roundNumber: Int,
        playerId: Int,
        handType: String,
        handRank: Int,
        rollsRemaining: Int,
    ): Int

    fun findById(id: Int): GameHand?

    fun findByMatchAndRound(
        matchId: Int,
        roundNumber: Int,
    ): List<GameHand>

    fun findByPlayerInRound(
        matchId: Int,
        roundNumber: Int,
        playerId: Int,
    ): GameHand?

    fun updateHand(
        id: Int,
        handType: String,
        handRank: Int,
        rollsRemaining: Int,
    ): Boolean

    fun deletePlayerHandInRound(
        matchId: Int,
        roundNumber: Int,
        playerId: Int,
    ): Boolean
}
