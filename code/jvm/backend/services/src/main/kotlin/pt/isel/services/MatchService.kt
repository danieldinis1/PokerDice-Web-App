package pt.isel.services

import jakarta.inject.Named
import pt.isel.domain.game.Match
import pt.isel.repository.TransactionManager

sealed class MatchError {
    data object InvalidNumberOfRounds : MatchError()

    data object InvalidMaxRounds : MatchError()

    data object MatchNotFound : MatchError()

    data object LobbyNotFound : MatchError()

    data object InsufficientPlayers : MatchError()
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
            } else {
                val lobbyPlayers = trx.repoLobbies.getPlayersInLobby(lobbyId)
                if (lobbyPlayers.isEmpty()) {
                    failure(MatchError.LobbyNotFound)
                } else if (lobbyPlayers.size < 2) {
                    failure(MatchError.InsufficientPlayers)
                } else {
                    val matchId = trx.repoMatches.createMatch(lobbyId, currentRound, maxRounds)
                    
                    lobbyPlayers.forEach { player ->
                        trx.repoMatches.addPlayerToMatch(matchId, player.id)
                        // Deduct 1 balance and increment totalBets_placed for each player at the start of the first round
                        trx.repoUsers.deductBalanceAndIncrementBets(player.id, 1)
                    }

                    val randomPlayer = lobbyPlayers.random()

                    trx.repoRounds.createRound(
                        matchId = matchId,
                        roundNumber = 1,
                        playerTurn = randomPlayer.username,
                        bet = 1,
                        totalTurns = lobbyPlayers.size,
                    )

                    val match = trx.repoMatches.findById(matchId)!!
                    success(match)
                }
            }
        }
    }

    fun getMatchById(id: Int): Match? {
        return trxManager.run { trx ->
            trx.repoMatches.findById(id)
        }
    }
}
