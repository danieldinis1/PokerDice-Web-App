package pt.isel.services

import jakarta.inject.Named
import pt.isel.domain.game.Dice
import pt.isel.domain.game.GameHand
import pt.isel.domain.game.Hand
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
) {
    /**
     * Verifica e remove jogadores sem saldo suficiente no início de cada round
     * Remove o jogador de MATCH_PLAYERS, deleta as hands e atualiza total_turns
     * Retorna a lista de jogadores que permanecem no match
     */
    private fun removePlayersWithInsufficientBalance(
        trx: pt.isel.repository.Transaction,
        matchId: Int,
    ): List<String> {
        val playersInMatch = trx.repoRounds.getPlayersInMatch(matchId)
        val removedPlayers = mutableListOf<String>()

        // Get the lobby associated with this match
        val match = trx.repoMatches.findById(matchId)
        val lobbyId = match?.lobbyId

        val currentMatchPlayerIds = playersInMatch.mapNotNull { trx.repoUsers.getUserByUsername(it)?.id }

        playersInMatch.forEach { playerUsername ->
            val player = trx.repoUsers.getUserByUsername(playerUsername)
            if (player == null || player.balance <= 0) {
                // Remove player from match and lobby
                if (player != null) {
                    trx.repoRounds.removePlayerFromMatch(matchId, player.id)
                    // Remove player from lobby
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

    fun rollDiceForPlayer(
        matchId: Int,
        roundNumber: Int,
        playerId: Int,
        dicesToRoll: List<Int>,
    ): Either<HandsError, GameHand> {
        return trxManager.run { trx ->
            // Verificar se o match existe
            val match =
                trx.repoMatches.findById(matchId)
                    ?: return@run failure(HandsError.MatchNotFound)

            // Verificar se a round existe
            val round =
                trx.repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)
                    ?: return@run failure(HandsError.RoundNotFound)

            // Verificar se a round já terminou
            if (round.isFinished) {
                return@run failure(HandsError.RoundAlreadyFinished)
            }

            // Verificar se o jogador existe
            val player =
                trx.repoUsers.findById(playerId)
                    ?: return@run failure(HandsError.PlayerNotFound)

            // Verificar se é a vez do jogador
            if (round.playerTurn != player.username) {
                return@run failure(HandsError.NotPlayerTurn)
            }

            // Buscar ou criar hand do jogador para esta round
            var gameHand = trx.repoGameHands.findByPlayerInRound(matchId, roundNumber, playerId)

            if (gameHand == null) {
                // Primeira vez - criar uma nova hand usando o domain (TODO() - IMPROVE)
                val initialDices = Array(5) { Dice.roll() }
                val hand = Hand(initialDices)
                val dicesJson = initialDices.joinToString(",") { it.symbol }
                val handRank = hand.rank.value

                val handId =
                    trx.repoGameHands.createHand(
                        matchId = matchId,
                        roundNumber = roundNumber,
                        playerId = playerId,
                        handType = dicesJson,
                        handRank = handRank,
                        rollsRemaining = 2,
                    )

                gameHand = trx.repoGameHands.findById(handId)!!
            } else {
                if (gameHand.rollsRemaining <= 0) {
                    return@run failure(HandsError.NoRollsRemaining)
                }

                val currentDiceSymbols = gameHand.handType.split(",")
                val currentDices = currentDiceSymbols.mapNotNull { symbol: String -> Dice.fromSymbol(symbol) }.toTypedArray()

                val hand = Hand(currentDices)

                val newDices = hand.rollHand(dicesToRoll)
                val dicesJson = newDices.joinToString(",") { it.symbol }
                val handRank = hand.rank.value

                trx.repoGameHands.updateHand(
                    id = gameHand.id,
                    handType = dicesJson,
                    handRank = handRank,
                    rollsRemaining = gameHand.rollsRemaining - 1,
                )

                gameHand = trx.repoGameHands.findById(gameHand.id)!!
            }

            val updatedHand = trx.repoGameHands.findById(gameHand.id)!!
            val currentMatchPlayerIds = trx.repoRounds.getPlayersInMatch(matchId).mapNotNull { trx.repoUsers.getUserByUsername(it)?.id }
            val newDicesSymbols = updatedHand.handType.split(",")

            eventManager.notifyDiceRolled(
                matchId = matchId,
                playerId = playerId,
                dices = newDicesSymbols,
                rollsRemaining = updatedHand.rollsRemaining,
                matchPlayerIds = currentMatchPlayerIds,
            )
            if (updatedHand.rollsRemaining <= 0) {
                trx.repoRounds.incrementTurnsPlayed(matchId, roundNumber)

                val updatedRound = trx.repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)!!

                if (updatedRound.turnsPlayed >= updatedRound.totalTurns) {
                    val match = trx.repoMatches.findById(matchId)!!

                    // Finish current round first
                    val winnerId = trx.repoRounds.getWinnerId(matchId, roundNumber)
                    val playersBeforeCheck = trx.repoRounds.getPlayersInMatch(matchId)

                    val playersInMatchIds = playersBeforeCheck.mapNotNull { trx.repoUsers.getUserByUsername(it)?.id }

                    val totalPot = playersBeforeCheck.size * round.bet

                    // Award winnings to winner's balance
                    trx.repoUsers.awardWinnings(winnerId, playersBeforeCheck.size, round.bet)

                    eventManager.notifyRoundEnded(matchId, roundNumber, winnerId, playersInMatchIds)

                    val winnerUser = trx.repoUsers.findById(winnerId)
                    if (winnerUser != null) {
                        eventManager.notifyUpdatePlayerBalance(matchId, winnerId, winnerUser.balance, playersInMatchIds)
                    }

                    // Track coins won in this match
                    trx.repoRounds.incrementPlayerCoinsWon(matchId, winnerId, totalPot)

                    trx.repoRounds.markAsFinished(matchId, roundNumber, winnerId)

                    // Check if this was the last round
                    if (roundNumber >= match.maxRounds) {
                        // Match acabou - determinar vencedor pelos coins ganhos NESTE match
                        val finalWinnerId = trx.repoRounds.getPlayerWithMostCoinsWon(matchId)
                        if (finalWinnerId != null) {
                            trx.repoMatches.setWinner(matchId, finalWinnerId)
                            eventManager.notifyMatchEnded(matchId, match.lobbyId, finalWinnerId, playersInMatchIds)
                        }
                        return@run success(updatedHand)
                    }

                    // Ainda há rounds para jogar
                    trx.repoMatches.incrementCurrentRound(matchId)

                    // Check and remove players without sufficient balance before creating next round
                    val playersWithBalance = removePlayersWithInsufficientBalance(trx, matchId)

                    val remainingPlayersIds = playersWithBalance.mapNotNull { trx.repoUsers.getUserByUsername(it)?.id }

                    // If less than 2 players remain, end the match
                    if (playersWithBalance.size < 2) {
                        if (playersWithBalance.size == 1) {
                            // Last player standing wins by default
                            val lastPlayer = trx.repoUsers.getUserByUsername(playersWithBalance[0])
                            if (lastPlayer != null) {
                                trx.repoMatches.setWinner(matchId, lastPlayer.id)
                                eventManager.notifyMatchEnded(matchId, match.lobbyId, lastPlayer.id, playersInMatchIds)
                            }
                        } else {
                            // No players left with balance - winner is who won most coins
                            val finalWinnerId = trx.repoRounds.getPlayerWithMostCoinsWon(matchId)
                            if (finalWinnerId != null) {
                                trx.repoMatches.setWinner(matchId, finalWinnerId)
                                eventManager.notifyMatchEnded(matchId, match.lobbyId, finalWinnerId, playersInMatchIds)
                            }
                        }
                        return@run success(updatedHand)
                    }

                    // Deduct balance from remaining players with sufficient balance
                    playersWithBalance.forEach { playerUsername ->
                        val playerUser = trx.repoUsers.getUserByUsername(playerUsername)
                        if (playerUser != null) {
                            trx.repoUsers.deductBalanceAndIncrementBets(playerUser.id, 1)
                            eventManager.notifyUpdatePlayerBalance(matchId, playerUser.id, playerUser.balance - 1, remainingPlayersIds)
                        }
                    }

                    val randomPlayer = playersWithBalance.random()
                    trx.repoRounds.createRound(
                        matchId = matchId,
                        roundNumber = roundNumber + 1,
                        playerTurn = randomPlayer,
                        bet = 1,
                        totalTurns = playersWithBalance.size,
                    )
                    val randomPlayerId = trx.repoUsers.getUserByUsername(randomPlayer)?.id
                    if (randomPlayerId != null) {
                        eventManager.notifyRoundStarted(matchId, roundNumber + 1, listOf(randomPlayerId), remainingPlayersIds)
                    }
                } else {
                    // Ainda há jogadores para jogar, avançar para o próximo
                    val nextPlayer = trx.repoRounds.getNextPlayerInTurn(matchId, player.username)
                    if (nextPlayer != null) {
                        trx.repoRounds.updatePlayerTurn(matchId, roundNumber, nextPlayer)

                        val nextPlayerId = trx.repoUsers.getUserByUsername(nextPlayer)?.id
                        val playersInMatchIds =
                            trx.repoRounds.getPlayersInMatch(
                                matchId,
                            ).mapNotNull { trx.repoUsers.getUserByUsername(it)?.id }

                        if (nextPlayerId != null) {
                            eventManager.notifyRoundStarted(matchId, roundNumber, listOf(nextPlayerId), playersInMatchIds)
                        }
                    }
                }
            }

            success(updatedHand)
        }
    }

    /**
     * Obtém a hand atual do jogador em uma round
     */
    fun getPlayerHand(
        matchId: Int,
        roundNumber: Int,
        playerId: Int,
    ): Either<HandsError, GameHand?> {
        return trxManager.run { trx ->
            // Verificar se o match existe
            trx.repoMatches.findById(matchId)
                ?: return@run failure(HandsError.MatchNotFound)

            // Verificar se a round existe
            trx.repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)
                ?: return@run failure(HandsError.RoundNotFound)

            val gameHand = trx.repoGameHands.findByPlayerInRound(matchId, roundNumber, playerId)
            success(gameHand)
        }
    }

    /**
     * Obtém todas as hands de uma round
     */
    fun getAllHandsInRound(
        matchId: Int,
        roundNumber: Int,
    ): Either<HandsError, List<GameHand>> {
        return trxManager.run { trx ->
            // Verificar se o match existe
            trx.repoMatches.findById(matchId)
                ?: return@run failure(HandsError.MatchNotFound)

            // Verificar se a round existe
            trx.repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)
                ?: return@run failure(HandsError.RoundNotFound)

            val hands = trx.repoGameHands.findByMatchAndRound(matchId, roundNumber)
            success(hands)
        }
    }

    /**
     * Jogador decide skipar a vez - parar de jogar e passar a vez
     */
    fun skipTurn(
        matchId: Int,
        roundNumber: Int,
        playerId: Int,
    ): Either<HandsError, String> {
        return trxManager.run { trx ->
            // Verificar se o match existe
            trx.repoMatches.findById(matchId)
                ?: return@run failure(HandsError.MatchNotFound)

            // Verificar se a round existe
            val round =
                trx.repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)
                    ?: return@run failure(HandsError.RoundNotFound)

            // Verificar se a round já terminou
            if (round.isFinished) {
                return@run failure(HandsError.RoundAlreadyFinished)
            }

            // Verificar se o jogador existe
            val player =
                trx.repoUsers.findById(playerId)
                    ?: return@run failure(HandsError.PlayerNotFound)

            // Verificar se é a vez do jogador
            if (round.playerTurn != player.username) {
                return@run failure(HandsError.NotPlayerTurn)
            }

            val playersInMatch = trx.repoRounds.getPlayersInMatch(matchId)
            if (!playersInMatch.contains(player.username)) {
                return@run failure(HandsError.PlayerNotInMatch)
            }

            val playersInMatchIds =
                playersInMatch.mapNotNull { username ->
                    trx.repoUsers.getUserByUsername(username)?.id
                }

            eventManager.notifyTurnSkipped(matchId, playerId, playersInMatchIds)

            // Incrementar turns_played quando jogador pula a vez
            trx.repoRounds.incrementTurnsPlayed(matchId, roundNumber)

            // Buscar round atualizada para verificar se completou
            val updatedRound = trx.repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)!!

            if (updatedRound.turnsPlayed >= updatedRound.totalTurns) {
                // Todos os jogadores jogaram, avançar para próxima round
                val match = trx.repoMatches.findById(matchId)!!

                val playersInMatchIds = playersInMatch.mapNotNull { trx.repoUsers.getUserByUsername(it)?.id }

                // Finish current round first
                val winnerId = trx.repoRounds.getWinnerId(matchId, roundNumber)
                val totalPot = playersInMatch.size * round.bet

                trx.repoUsers.awardWinnings(winnerId, playersInMatch.size, round.bet)

                eventManager.notifyRoundEnded(matchId, roundNumber, winnerId, playersInMatchIds)

                val winnerUser = trx.repoUsers.findById(winnerId)
                if (winnerUser != null) {
                    eventManager.notifyUpdatePlayerBalance(matchId, winnerId, winnerUser.balance, playersInMatchIds)
                }

                // Track coins won in this match
                trx.repoRounds.incrementPlayerCoinsWon(matchId, winnerId, totalPot)

                trx.repoRounds.markAsFinished(matchId, roundNumber, winnerId)

                // Check if this was the last round
                if (roundNumber >= match.maxRounds) {
                    // Match acabou - determinar vencedor pelos coins ganhos
                    val finalWinnerId = trx.repoRounds.getPlayerWithMostCoinsWon(matchId)
                    if (finalWinnerId != null) {
                        trx.repoMatches.setWinner(matchId, finalWinnerId)
                        eventManager.notifyMatchEnded(matchId, match.lobbyId, finalWinnerId, playersInMatchIds)
                    }
                    return@run success("Match completed! All rounds finished.")
                }

                // Ainda há rounds para jogar
                trx.repoMatches.incrementCurrentRound(matchId)

                // Check and remove players without sufficient balance before creating next round
                val playersWithBalance = removePlayersWithInsufficientBalance(trx, matchId)

                val remainingPlayersIds = playersWithBalance.mapNotNull { trx.repoUsers.getUserByUsername(it)?.id }

                // If less than 2 players remain, end the match
                if (playersWithBalance.size < 2) {
                    if (playersWithBalance.size == 1) {
                        val lastPlayer = trx.repoUsers.getUserByUsername(playersWithBalance[0])
                        if (lastPlayer != null) {
                            trx.repoMatches.setWinner(matchId, lastPlayer.id)
                            eventManager.notifyMatchEnded(matchId, match.lobbyId, lastPlayer.id, playersInMatchIds)
                        }
                    } else {
                        // No players left with balance - winner is who won most coins
                        val finalWinnerId = trx.repoRounds.getPlayerWithMostCoinsWon(matchId)
                        if (finalWinnerId != null) {
                            trx.repoMatches.setWinner(matchId, finalWinnerId)
                            eventManager.notifyMatchEnded(matchId, match.lobbyId, finalWinnerId, playersInMatchIds)
                        }
                    }
                    return@run success("Match ended! Not enough players with sufficient balance.")
                }

                // Deduct balance from remaining players with sufficient balance
                playersWithBalance.forEach { playerUsername ->
                    val playerUser = trx.repoUsers.getUserByUsername(playerUsername)
                    if (playerUser != null) {
                        trx.repoUsers.deductBalanceAndIncrementBets(playerUser.id, 1)

                        eventManager.notifyUpdatePlayerBalance(matchId, playerUser.id, playerUser.balance - 1, remainingPlayersIds)
                    }
                }

                val randomPlayer = playersWithBalance.random()
                trx.repoRounds.createRound(
                    matchId = matchId,
                    roundNumber = roundNumber + 1,
                    playerTurn = randomPlayer,
                    bet = 1,
                    totalTurns = playersWithBalance.size,
                )

                val randomPlayerId = trx.repoUsers.getUserByUsername(randomPlayer)?.id
                if (randomPlayerId != null) {
                    eventManager.notifyRoundStarted(matchId, roundNumber + 1, listOf(randomPlayerId), remainingPlayersIds)
                }

                success("Round completed! New round ${roundNumber + 1} created. Next player: $randomPlayer")
            } else {
                // Ainda há jogadores para jogar, avançar para o próximo
                val nextPlayer = trx.repoRounds.getNextPlayerInTurn(matchId, player.username)
                if (nextPlayer != null) {
                    trx.repoRounds.updatePlayerTurn(matchId, roundNumber, nextPlayer)

                    val nextPlayerId = trx.repoUsers.getUserByUsername(nextPlayer)?.id
                    val playersInMatchIds = playersInMatch.mapNotNull { trx.repoUsers.getUserByUsername(it)?.id }

                    if (nextPlayerId != null) {
                        eventManager.notifyRoundStarted(matchId, roundNumber, listOf(nextPlayerId), playersInMatchIds)
                    }

                    success("Turn passed to $nextPlayer")
                } else {
                    success("No more players in turn rotation")
                }
            }
        }
    }

    /**
     * Obtém informações sobre o turno atual
     */
    fun getCurrentTurnInfo(
        matchId: Int,
        roundNumber: Int,
    ): Either<HandsError, Map<String, Any>> {
        return trxManager.run { trx ->
            // Verificar se o match existe
            trx.repoMatches.findById(matchId)
                ?: return@run failure(HandsError.MatchNotFound)

            // Verificar se a round existe
            val round =
                trx.repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)
                    ?: return@run failure(HandsError.RoundNotFound)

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
