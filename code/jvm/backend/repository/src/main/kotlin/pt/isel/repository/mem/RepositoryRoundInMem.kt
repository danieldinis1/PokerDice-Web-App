package pt.isel.repository.mem

import pt.isel.domain.game.Round
import pt.isel.repository.RepositoryRound
import java.util.concurrent.atomic.AtomicInteger

class RepositoryRoundInMem : RepositoryRound {

    private val rounds = mutableMapOf<Int, Round>()
    private val matchRounds = mutableMapOf<Int, MutableList<Round>>()
    private val idGenerator = AtomicInteger(1)

    override fun createRound(
        matchId: Int,
        roundNumber: Int,
        playerTurn: String,
        bet: Int,
        totalTurns: Int
    ): Int {
        val id = idGenerator.getAndIncrement()
        val round = Round(
            id = id,
            matchId = matchId,
            roundNumber = roundNumber,
            playerTurn = playerTurn,
            bet = bet,
            totalTurns = totalTurns,
            winner = null,
            isFinished = false,
            turnsPlayed = 0
        )
        rounds[id] = round
        matchRounds.computeIfAbsent(matchId) { mutableListOf() }.add(round)
        return id
    }


    override fun findByMatchId(matchId: Int): List<Round> =
        matchRounds[matchId]?.toList() ?: emptyList()

    override fun findByMatchIdAndRoundNumber(matchId: Int, roundNumber: Int): Round? =
        matchRounds[matchId]?.find { it.roundNumber == roundNumber }

    override fun updatePlayerTurn(matchId: Int, roundNumber: Int, playerTurn: String) {
        val round = findByMatchIdAndRoundNumber(matchId, roundNumber)
        if (round != null) {
            val updated = round.copy(playerTurn = playerTurn)
            rounds[round.id] = updated
            matchRounds[matchId]?.let { list ->
                val idx = list.indexOfFirst { it.roundNumber == roundNumber }
                if (idx != -1) list[idx] = updated
            }
        }
    }


    override fun markAsFinished(matchId: Int, roundNumber: Int, winnerId: Int) {
        val round = findByMatchIdAndRoundNumber(matchId, roundNumber)
        if (round != null) {
            val updated = round.copy(isFinished = true, winner = winnerId)
            rounds[round.id] = updated
            matchRounds[matchId]?.let { list ->
                val idx = list.indexOfFirst { it.roundNumber == roundNumber }
                if (idx != -1) list[idx] = updated
            }
        }
    }


    override fun getPlayersInMatch(matchId: Int): List<String> =
        matchRounds[matchId]?.map { it.playerTurn }?.distinct() ?: emptyList()


    override fun getNextPlayerInTurn(matchId: Int, currentPlayer: String): String? {
        val players = getPlayersInMatch(matchId)
        val idx = players.indexOf(currentPlayer)
        return if (idx != -1 && players.isNotEmpty()) players[(idx + 1) % players.size] else null
    }

    override fun incrementTurnsPlayed(matchId: Int, roundNumber: Int) {
        val round = findByMatchIdAndRoundNumber(matchId, roundNumber)
        if (round != null) {
            val updated = round.copy(turnsPlayed = round.turnsPlayed + 1)
            rounds[round.id] = updated
            matchRounds[matchId]?.let { list ->
                val idx = list.indexOfFirst { it.roundNumber == roundNumber }
                if (idx != -1) list[idx] = updated
            }
        }
    }


    override fun findById(id: Int): Round? = rounds[id]

    override fun findAll(): List<Round> = rounds.values.toList()

    override fun save(entity: Round) {
        rounds[entity.id] = entity
        matchRounds.computeIfAbsent(entity.matchId) { mutableListOf() }
            .removeIf { it.roundNumber == entity.roundNumber }
        matchRounds[entity.matchId]?.add(entity)
    }

    override fun getWinnerId(matchId: Int, roundNumber: Int): Int {
        val round = findByMatchIdAndRoundNumber(matchId, roundNumber)
        return round?.winner ?: -1
    }

    override fun deleteById(id: Int) {
        val round = rounds.remove(id)
        if (round != null) {
            matchRounds[round.matchId]?.removeIf { it.id == id }
        }
    }

    override fun clear() {
        rounds.clear()
        matchRounds.clear()
    }
}
