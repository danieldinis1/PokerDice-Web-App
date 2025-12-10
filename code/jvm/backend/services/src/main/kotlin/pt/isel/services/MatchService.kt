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
class MatchService(
    private val trxManager: TransactionManager,
    private val eventManager: MatchEventManager,
) {
    fun createMatch(
        lobbyId: Int,
        currentRound: Int,
        maxRounds: Int,
    ): Either<MatchError, Match> {
        if (currentRound <= 0) return failure(MatchError.InvalidNumberOfRounds)
        if (maxRounds <= 0) return failure(MatchError.InvalidMaxRounds)

        return trxManager.run { trx ->
            val lobby = trx.repoLobbies.findById(lobbyId) ?: return@run failure(MatchError.LobbyNotFound)
            val lobbyPlayers = trx.repoLobbies.getPlayersInLobby(lobbyId)

            if (lobbyPlayers.isEmpty()) return@run failure(MatchError.LobbyNotFound)
            if (lobbyPlayers.size < 2) return@run failure(MatchError.InsufficientPlayers)

            val matchId = trx.repoMatches.createMatch(lobbyId, currentRound, maxRounds)

            val actualPlayers = lobbyPlayers.mapNotNull { player -> trx.repoUsers.findById(player.id) }
            val matchPlayerIds = actualPlayers.map { it.id }
            val playerUsernames = actualPlayers.map { it.username }

            eventManager.notifyMatchStarted(matchId, lobbyId, maxRounds, matchPlayerIds)

            (trx.repoRounds as? pt.isel.repository.mem.RepositoryRoundInMem)
                ?.initializeMatchPlayers(matchId, playerUsernames)

            actualPlayers.forEach { user ->
                trx.repoMatches.addPlayerToMatch(matchId, user.id)
                trx.repoUsers.deductBalanceAndIncrementBets(user.id, 1)

                eventManager.notifyUpdatePlayerBalance(matchId, user.id, user.balance - 1, matchPlayerIds)
            }

            val randomPlayer = actualPlayers.random()

            trx.repoRounds.createRound(
                matchId = matchId,
                roundNumber = 1,
                playerTurn = randomPlayer.username,
                bet = 1,
                totalTurns = actualPlayers.size,
            )

            eventManager.notifyRoundStarted(
                matchId = matchId,
                roundNumber = 1,
                currentPlayerIds = listOf(randomPlayer.id),
                matchPlayerIds = matchPlayerIds,
            )

            val match = trx.repoMatches.findById(matchId)!!
            success(match)
        }
    }

    fun getMatchById(id: Int): Match? {
        return trxManager.run { trx -> trx.repoMatches.findById(id) }
    }
}
