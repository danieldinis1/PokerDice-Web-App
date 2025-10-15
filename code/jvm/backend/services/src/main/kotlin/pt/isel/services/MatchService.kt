package pt.isel.services

import jakarta.inject.Named
import pt.isel.domain.game.Match
import pt.isel.repository.TransactionManager

sealed class MatchError {
    data object InvalidNumberOfRounds : MatchError()

    data object InvalidMaxRounds : MatchError()

    data object MatchNotFound : MatchError()

    data object LobbyNotFound : MatchError()
}

@Named
class MatchService(private val trxManager: TransactionManager) {
    fun createMatch(
        lobbyId: Int,
        currentRound: Int,
        maxRounds: Int,
    ): Either<MatchError, Match> {
        if (currentRound <= 0) {
            return failure(MatchError.InvalidNumberOfRounds)
        }
        if (maxRounds <= 0) {
            return failure(MatchError.InvalidMaxRounds)
        }
        return trxManager.run { trx ->
            val lobby = trx.repoLobbies.findById(lobbyId)
            if (lobby == null) {
                failure(MatchError.LobbyNotFound)
            }
            val matchId = trx.repoMatches.createMatch(lobbyId, currentRound, maxRounds)
            val match = trx.repoMatches.findById(matchId)!!
            success(match)
        }
    }

    fun getMatchById(id: Int): Match? {
        return trxManager.run { trx ->
            trx.repoMatches.findById(id)
        }
    }
}
