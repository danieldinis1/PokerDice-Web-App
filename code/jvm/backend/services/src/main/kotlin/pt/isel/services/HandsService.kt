package pt.isel.services

import jakarta.inject.Named
import pt.isel.domain.game.Dice
import pt.isel.domain.game.GameHand
import pt.isel.domain.game.Hand
import pt.isel.domain.game.Hold
import pt.isel.repository.TransactionManager

sealed class HandsError {
    data object MatchNotFound : HandsError()

    data object RoundNotFound : HandsError()

    data object PlayerNotFound : HandsError()

    data object NotPlayerTurn : HandsError()

    data object HandNotFound : HandsError()

    data object NoRollsRemaining : HandsError()

    data object PlayerNotInMatch : HandsError()
}

@Named
class HandsService(private val trxManager: TransactionManager) {
    /**
     * Rola os dados para o jogador na sua vez
     * Gera uma nova hand com 5 dados aleatórios
     */
    fun rollDiceForPlayer(
        matchId: Int,
        roundNumber: Int,
        playerId: Int,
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
                // Primeira vez jogando - criar uma nova hand usando o domain
                val initialDices = Array(5) { Dice.roll() }
                val hand = Hand(initialDices, List(5) { Hold.ROLL })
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
                // Verificar se ainda tem rolagens restantes
                if (gameHand.rollsRemaining <= 0) {
                    return@run failure(HandsError.NoRollsRemaining)
                }

                // Converter a hand atual do JSON para Array<Dice>
                val currentDiceSymbols = gameHand.handType.split(",")
                val currentDices = currentDiceSymbols.mapNotNull { symbol: String -> Dice.fromSymbol(symbol) }.toTypedArray()

                // Criar uma Hand do domain com todos os dados marcados para rolar
                val hand = Hand(currentDices, List(5) { Hold.ROLL })

                // Usar o método rollHand() do domain para rolar os dados
                val newDices = hand.rollHand()
                val dicesJson = newDices.joinToString(",") { it.symbol }
                val handRank = hand.rank.value

                // Atualizar a hand
                trx.repoGameHands.updateHand(
                    id = gameHand.id,
                    handType = dicesJson,
                    handRank = handRank,
                    rollsRemaining = gameHand.rollsRemaining - 1,
                )

                gameHand = trx.repoGameHands.findById(gameHand.id)!!
            }

            // Verificar se precisa avançar para o próximo jogador automaticamente
            val updatedHand = trx.repoGameHands.findById(gameHand.id)!!
            if (updatedHand.rollsRemaining <= 0) {
                // Sem mais rolagens, incrementar turns_played
                trx.repoRounds.incrementTurnsPlayed(matchId, roundNumber)

                // Buscar round atualizada para verificar se completou
                val updatedRound = trx.repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)!!

                if (updatedRound.turnsPlayed >= updatedRound.totalTurns) {
                    // Todos os jogadores jogaram, avançar para próxima round
                    val match = trx.repoMatches.findById(matchId)!!
                    if (roundNumber < match.maxRounds) {
                        // Criar próxima round
                        val playersInMatch = trx.repoRounds.getPlayersInMatch(matchId)
                        val randomPlayer = playersInMatch.random()

                        // Deduct 1 balance and increment totalBets_placed for each player before creating the new round
                        val playersInMatchFull = trx.repoRounds.getPlayersInMatch(matchId)
                        playersInMatchFull.forEach { playerUsername ->
                            val playerUser = trx.repoUsers.getUserByUsername(playerUsername)
                            if (playerUser != null) {
                                trx.repoUsers.deductBalanceAndIncrementBets(playerUser.id, 1)
                            }
                        }

                        trx.repoRounds.createRound(
                            matchId = matchId,
                            roundNumber = roundNumber + 1,
                            playerTurn = randomPlayer,
                            bet = 1,
                            totalTurns = playersInMatch.size,
                        )
                        val winnerId = trx.repoRounds.getWinnerId(matchId, roundNumber)
                        trx.repoUsers.awardWinnings(winnerId, playersInMatch.size, round.bet)
                        trx.repoRounds.markAsFinished(matchId, roundNumber, winnerId)
                        trx.repoMatches.incrementCurrentRound(matchId)
                    }
                } else {
                    // Ainda há jogadores para jogar, avançar para o próximo
                    val nextPlayer = trx.repoRounds.getNextPlayerInTurn(matchId, player.username)
                    if (nextPlayer != null) {
                        trx.repoRounds.updatePlayerTurn(matchId, roundNumber, nextPlayer)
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
     * Jogador decide pular a vez - parar de jogar e passar a vez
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

            // Verificar se o jogador existe
            val player =
                trx.repoUsers.findById(playerId)
                    ?: return@run failure(HandsError.PlayerNotFound)

            // Verificar se é a vez do jogador
            if (round.playerTurn != player.username) {
                return@run failure(HandsError.NotPlayerTurn)
            }

            // Verificar se o jogador está no match
            val playersInMatch = trx.repoRounds.getPlayersInMatch(matchId)
            if (!playersInMatch.contains(player.username)) {
                return@run failure(HandsError.PlayerNotInMatch)
            }

            // Incrementar turns_played quando jogador pula a vez
            trx.repoRounds.incrementTurnsPlayed(matchId, roundNumber)

            // Buscar round atualizada para verificar se completou
            val updatedRound = trx.repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)!!

            if (updatedRound.turnsPlayed >= updatedRound.totalTurns) {
                // Todos os jogadores jogaram, avançar para próxima round
                val match = trx.repoMatches.findById(matchId)!!
                if (roundNumber < match.maxRounds) {
                    // Criar próxima round
                    val randomPlayer = playersInMatch.random()

                    // Deduct 1 balance and increment totalBets_placed for each player before creating the new round
                    playersInMatch.forEach { playerUsername ->
                        val playerUser = trx.repoUsers.getUserByUsername(playerUsername)
                        if (playerUser != null) {
                            trx.repoUsers.deductBalanceAndIncrementBets(playerUser.id, 1)
                        }
                    }

                    trx.repoRounds.createRound(
                        matchId = matchId,
                        roundNumber = roundNumber + 1,
                        playerTurn = randomPlayer,
                        bet = 1,
                        totalTurns = playersInMatch.size,
                    )

                    // Marcar round atual como terminada
                    val winnerId = trx.repoRounds.getWinnerId(matchId, roundNumber)
                    trx.repoUsers.awardWinnings(winnerId, playersInMatch.size, round.bet)
                    trx.repoRounds.markAsFinished(matchId, roundNumber, winnerId)
                    trx.repoMatches.incrementCurrentRound(matchId)
                    success("Round completed! New round ${roundNumber + 1} created. Next player: $randomPlayer")
                } else {
                    // Match acabou
                    val winnerId = trx.repoRounds.getWinnerId(matchId, roundNumber)
                    trx.repoUsers.awardWinnings(winnerId, playersInMatch.size, round.bet)
                    trx.repoRounds.markAsFinished(matchId, roundNumber, winnerId)
                    trx.repoMatches.incrementCurrentRound(matchId)
                    success("Match completed! All rounds finished.")
                }
            } else {
                // Ainda há jogadores para jogar, avançar para o próximo
                val nextPlayer = trx.repoRounds.getNextPlayerInTurn(matchId, player.username)
                if (nextPlayer != null) {
                    trx.repoRounds.updatePlayerTurn(matchId, roundNumber, nextPlayer)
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
