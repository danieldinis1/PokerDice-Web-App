package pt.isel.repository

import pt.isel.domain.PlayerInfoModel
import pt.isel.domain.game.Match

interface RepositoryMatch : Repository<Match> {
    fun createMatch(
        lobbyId: Int,
        currentRound: Int,
        maxRounds: Int,
    ): Int

    fun addPlayerToMatch(
        matchId: Int,
        playerId: Int,
    )

    fun incrementCurrentRound(matchId: Int)

    fun setWinner(
        matchId: Int,
        winnerId: Int,
    )

    fun countMatchesByPlayerId(playerId: Int): Int

    fun getPlayersInMatchInfo(
        matchId: Int,
        roundId: Int,
    ): List<PlayerInfoModel>
}
