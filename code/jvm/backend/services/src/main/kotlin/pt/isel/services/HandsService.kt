package pt.isel.services

import jakarta.inject.Named
import pt.isel.domain.game.Dice
import pt.isel.domain.game.GameHand
import pt.isel.domain.game.Hand
import pt.isel.repository.Transaction
import pt.isel.repository.TransactionManager

sealed class HandsError {
    data object MatchNotFound : HandsError()

    data object RoundNotFound : HandsError()

    data object PlayerNotFound : HandsError()

    data object NotPlayerTurn : HandsError()

    data object HandNotFound : HandsError()

    data object NoRollsRemaining : HandsError()

    data object PlayerNotInMatch : HandsError()

    data object RoundAlreadyFinished : HandsError()
}

@Named
class HandsService(
    private val trxManager: TransactionManager,
    private val eventManager: MatchEventManager,
    private val lobbyEventManager: LobbyEventManager,
) {
    private fun removePlayersWithInsufficientBalance(
        trx: pt.isel.repository.Transaction,
        matchId: Int,
    ): List<String> {
        val playersInMatch = trx.repoRounds.getPlayersInMatch(matchId)
        val removedPlayers = mutableListOf<String>()

        val match = trx.repoMatches.findById(matchId)
        val lobbyId = match?.lobbyId
        val currentMatchPlayerIds = playersInMatch.mapNotNull { trx.repoUsers.getUserByUsername(it)?.id }

        playersInMatch.forEach { playerUsername ->
            val player = trx.repoUsers.getUserByUsername(playerUsername)
            if (player == null || player.balance <= 0) {
                if (player != null) {
                    trx.repoRounds.removePlayerFromMatch(matchId, player.id)
                    if (lobbyId != null) {
                        trx.repoLobbies.leaveLobby(lobbyId, player.id)
                    }
                    removedPlayers.add(playerUsername)
                    eventManager.notifyPlayerLeave(matchId, player.id, currentMatchPlayerIds)
                }
            }
        }
        return trx.repoRounds.getPlayersInMatch(matchId)
    }

    private fun handleRoundEnd(
        trx: Transaction,
        matchId: Int,
        roundNumber: Int,
        roundBet: Int,
    ): Boolean {
        val winnerId = trx.repoRounds.getWinnerId(matchId, roundNumber)
        val playersInMatch = trx.repoRounds.getPlayersInMatch(matchId)
        val playersInMatchIds = playersInMatch.mapNotNull { trx.repoUsers.getUserByUsername(it)?.id }
        val totalPot = playersInMatch.size * roundBet

        val winnerUser = trx.repoUsers.findById(winnerId)
        val oldWinnerBalance = winnerUser?.balance ?: 0
        trx.repoUsers.awardWinnings(winnerId, playersInMatch.size, roundBet)
        val newWinnerBalance = oldWinnerBalance + totalPot

        if (winnerUser != null) {
            eventManager.notifyUpdatePlayerBalance(
                matchId,
                winnerId,
                oldWinnerBalance,
                newWinnerBalance,
                playersInMatchIds,
            )
        }

        eventManager.notifyRoundEnded(matchId, roundNumber, winnerId, playersInMatchIds)

        trx.repoRounds.incrementPlayerCoinsWon(matchId, winnerId, totalPot)
        trx.repoRounds.markAsFinished(matchId, roundNumber, winnerId)

        val match = trx.repoMatches.findById(matchId)!!

        if (roundNumber >= match.maxRounds) {
            val finalWinnerId = trx.repoRounds.getPlayerWithMostCoinsWon(matchId)
            if (finalWinnerId != null) {
                trx.repoMatches.setWinner(matchId, finalWinnerId)
                eventManager.notifyMatchEnded(matchId, match.lobbyId, finalWinnerId, playersInMatchIds)
                // Notify all users that the lobby is deleted
                lobbyEventManager.notifyLobbyDeleted(match.lobbyId)
                trx.repoLobbies.deleteById(match.lobbyId)
            } else {
                eventManager.notifyMatchEnded(matchId, match.lobbyId, finalWinnerId, playersInMatchIds)
                lobbyEventManager.notifyLobbyDeleted(match.lobbyId)
                trx.repoLobbies.deleteById(match.lobbyId)
            }
            return true
        }

        trx.repoMatches.incrementCurrentRound(matchId)
        val nextRoundNumber = roundNumber + 1

        val playersWithBalance = removePlayersWithInsufficientBalance(trx, matchId)
        val remainingPlayersIds = playersWithBalance.mapNotNull { trx.repoUsers.getUserByUsername(it)?.id }

        if (playersWithBalance.size < 2) {
            if (playersWithBalance.size == 1) {
                val lastPlayer = trx.repoUsers.getUserByUsername(playersWithBalance[0])
                if (lastPlayer != null) {
                    trx.repoMatches.setWinner(matchId, lastPlayer.id)
                    eventManager.notifyMatchEnded(matchId, match.lobbyId, lastPlayer.id, playersInMatchIds)
                    // Notify all users that the lobby is deleted
                    lobbyEventManager.notifyLobbyDeleted(match.lobbyId)
                    trx.repoLobbies.deleteById(match.lobbyId)
                }
            } else {
                val finalWinnerId = trx.repoRounds.getPlayerWithMostCoinsWon(matchId)
                if (finalWinnerId != null) {
                    trx.repoMatches.setWinner(matchId, finalWinnerId)
                    eventManager.notifyMatchEnded(matchId, match.lobbyId, finalWinnerId, playersInMatchIds)
                    // Notify all users that the lobby is deleted
                    lobbyEventManager.notifyLobbyDeleted(match.lobbyId)
                    trx.repoLobbies.deleteById(match.lobbyId)
                }
            }
            return true
        }

        val randomPlayer = playersWithBalance.random()
        trx.repoRounds.createRound(
            matchId = matchId,
            roundNumber = nextRoundNumber,
            playerTurn = randomPlayer,
            bet = 1,
            totalTurns = playersWithBalance.size,
        )

        val randomPlayerId = trx.repoUsers.getUserByUsername(randomPlayer)?.id

        if (randomPlayerId != null) {
            eventManager.notifyRoundStarted(
                matchId = matchId,
                roundNumber = nextRoundNumber,
                startPlayerId = randomPlayerId,
                currentPlayerIds = remainingPlayersIds,
                matchPlayerIds = remainingPlayersIds,
            )
        }

        playersWithBalance.forEach { playerUsername ->
            val playerUser = trx.repoUsers.getUserByUsername(playerUsername)
            if (playerUser != null) {
                val oldBalance = playerUser.balance
                trx.repoUsers.deductBalanceAndIncrementBets(playerUser.id, 1)
                eventManager.notifyUpdatePlayerBalance(
                    matchId,
                    playerUser.id,
                    oldBalance,
                    playerUser.balance - 1,
                    remainingPlayersIds,
                )
            }
        }

        return false
    }

    fun rollDiceForPlayer(
        matchId: Int,
        roundNumber: Int,
        playerId: Int,
        dicesToRoll: List<Int>,
    ): Either<HandsError, GameHand> {
        return trxManager.run { trx ->
            trx.repoMatches.findById(matchId) ?: return@run failure(HandsError.MatchNotFound)
            val round = trx.repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber) ?: return@run failure(HandsError.RoundNotFound)

            if (round.isFinished) return@run failure(HandsError.RoundAlreadyFinished)

            val player = trx.repoUsers.findById(playerId) ?: return@run failure(HandsError.PlayerNotFound)

            if (round.playerTurn != player.username) return@run failure(HandsError.NotPlayerTurn)

            var gameHand = trx.repoGameHands.findByPlayerInRound(matchId, roundNumber, playerId)

            if (gameHand == null) {
                // First roll logic
                val initialDices = Array(5) { Dice.roll() }
                val hand = Hand(initialDices)
                val dicesJson = initialDices.joinToString(",") { it.symbol }
                val handId = trx.repoGameHands.createHand(matchId, roundNumber, playerId, dicesJson, hand.rank.value, 2)
                gameHand = trx.repoGameHands.findById(handId)!!
            } else {
                // Subsequent rolls
                if (gameHand.rollsRemaining <= 0) return@run failure(HandsError.NoRollsRemaining)

                val currentDices = gameHand.handType.split(",").mapNotNull { Dice.fromSymbol(it) }.toTypedArray()
                val hand = Hand(currentDices)
                val newDices = hand.rollHand(dicesToRoll)
                val dicesJson = newDices.joinToString(",") { it.symbol }

                trx.repoGameHands.updateHand(gameHand.id, dicesJson, hand.rank.value, gameHand.rollsRemaining - 1)
                gameHand = trx.repoGameHands.findById(gameHand.id)!!
            }

            val updatedHand = trx.repoGameHands.findById(gameHand.id)!!
            val currentMatchPlayerIds = trx.repoRounds.getPlayersInMatch(matchId).mapNotNull { trx.repoUsers.getUserByUsername(it)?.id }

            eventManager.notifyDiceRolled(
                matchId,
                playerId,
                updatedHand.handType.split(","),
                updatedHand.rollsRemaining,
                updatedHand.handRank,
                currentMatchPlayerIds,
            )

            if (updatedHand.rollsRemaining <= 0) {
                trx.repoRounds.incrementTurnsPlayed(matchId, roundNumber)
                val updatedRound = trx.repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)!!

                if (updatedRound.turnsPlayed >= updatedRound.totalTurns) {
                    handleRoundEnd(trx, matchId, roundNumber, round.bet)
                } else {
                    val nextPlayer = trx.repoRounds.getNextPlayerInTurn(matchId, player.username)
                    if (nextPlayer != null) {
                        trx.repoRounds.updatePlayerTurn(matchId, roundNumber, nextPlayer)
                        val nextPlayerId = trx.repoUsers.getUserByUsername(nextPlayer)?.id

                        if (nextPlayerId != null) {
                            eventManager.notifyChangeTurnPlayer(matchId, roundNumber, nextPlayerId, currentMatchPlayerIds)
                        }
                    }
                }
            }

            success(updatedHand)
        }
    }

    fun skipTurn(
        matchId: Int,
        roundNumber: Int,
        playerId: Int,
    ): Either<HandsError, String> {
        return trxManager.run { trx ->
            trx.repoMatches.findById(matchId) ?: return@run failure(HandsError.MatchNotFound)
            val round = trx.repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber) ?: return@run failure(HandsError.RoundNotFound)

            if (round.isFinished) return@run failure(HandsError.RoundAlreadyFinished)

            val player = trx.repoUsers.findById(playerId) ?: return@run failure(HandsError.PlayerNotFound)

            if (round.playerTurn != player.username) return@run failure(HandsError.NotPlayerTurn)

            val playersInMatch = trx.repoRounds.getPlayersInMatch(matchId)
            if (!playersInMatch.contains(player.username)) return@run failure(HandsError.PlayerNotInMatch)

            val playersInMatchIds = playersInMatch.mapNotNull { trx.repoUsers.getUserByUsername(it)?.id }

            eventManager.notifyTurnSkipped(matchId, playerId, playersInMatchIds)

            trx.repoRounds.incrementTurnsPlayed(matchId, roundNumber)
            val updatedRound = trx.repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)!!

            if (updatedRound.turnsPlayed >= updatedRound.totalTurns) {
                val matchEnded = handleRoundEnd(trx, matchId, roundNumber, round.bet)
                if (matchEnded) {
                    success("Match completed.")
                } else {
                    success("Round completed. Next round started.")
                }
            } else {
                val nextPlayer = trx.repoRounds.getNextPlayerInTurn(matchId, player.username)
                if (nextPlayer != null) {
                    trx.repoRounds.updatePlayerTurn(matchId, roundNumber, nextPlayer)
                    val nextPlayerId = trx.repoUsers.getUserByUsername(nextPlayer)?.id

                    if (nextPlayerId != null) {
                        // CHANGED: Use notifyChangeTurnPlayer instead of notifyRoundStarted
                        eventManager.notifyChangeTurnPlayer(matchId, roundNumber, nextPlayerId, playersInMatchIds)
                    }
                    success("Turn passed to $nextPlayer")
                } else {
                    success("No more players in turn rotation")
                }
            }
        }
    }

    fun getAllHandsInRound(
        matchId: Int,
        roundNumber: Int,
    ): Either<HandsError, List<GameHand>> {
        return trxManager.run { trx ->
            trx.repoMatches.findById(matchId) ?: return@run failure(HandsError.MatchNotFound)
            trx.repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber) ?: return@run failure(HandsError.RoundNotFound)
            val hands = trx.repoGameHands.findByMatchAndRound(matchId, roundNumber)
            success(hands)
        }
    }

    fun getCurrentTurnInfo(
        matchId: Int,
        roundNumber: Int,
    ): Either<HandsError, Map<String, Any>> {
        return trxManager.run { trx ->
            trx.repoMatches.findById(matchId) ?: return@run failure(HandsError.MatchNotFound)
            val round = trx.repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber) ?: return@run failure(HandsError.RoundNotFound)
            val playersInMatch = trx.repoRounds.getPlayersInMatch(matchId)
            val nextPlayer = trx.repoRounds.getNextPlayerInTurn(matchId, round.playerTurn)

            val turnInfo =
                mapOf(
                    "currentPlayer" to round.playerTurn,
                    "nextPlayer" to (nextPlayer ?: "No next player"),
                    "allPlayers" to playersInMatch,
                    "isFinished" to round.isFinished,
                )
            success(turnInfo)
        }
    }
}
