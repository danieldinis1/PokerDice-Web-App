package pt.isel.repository.mem

import pt.isel.domain.game.GameHand
import pt.isel.repository.RepositoryGameHand
import java.util.concurrent.atomic.AtomicInteger

class RepositoryGameHandInMem : RepositoryGameHand {
    private val handsById = mutableMapOf<Int, GameHand>()
    private val idGenerator = AtomicInteger(1)

    override fun createHand(
        matchId: Int,
        roundNumber: Int,
        playerId: Int,
        handType: String,
        handRank: Int,
        rollsRemaining: Int,
    ): Int {
        val id = idGenerator.getAndIncrement()
        val hand =
            GameHand(
                id = id,
                matchId = matchId,
                roundNumber = roundNumber,
                playerId = playerId,
                handType = handType,
                handRank = handRank,
                rollsRemaining = rollsRemaining,
            )
        handsById[id] = hand
        return id
    }

    override fun findById(id: Int): GameHand? = handsById[id]

    override fun findByMatchAndRound(
        matchId: Int,
        roundNumber: Int,
    ): List<GameHand> = handsById.values.filter { it.matchId == matchId && it.roundNumber == roundNumber }

    override fun findByPlayerInRound(
        matchId: Int,
        roundNumber: Int,
        playerId: Int,
    ): GameHand? = handsById.values.find { it.matchId == matchId && it.roundNumber == roundNumber && it.playerId == playerId }

    override fun updateHand(
        id: Int,
        handType: String,
        handRank: Int,
        rollsRemaining: Int,
    ): Boolean {
        val hand = handsById[id] ?: return false
        handsById[id] =
            hand.copy(
                handType = handType,
                handRank = handRank,
                rollsRemaining = rollsRemaining,
            )
        return true
    }

    override fun deletePlayerHandInRound(
        matchId: Int,
        roundNumber: Int,
        playerId: Int,
    ): Boolean {
        val handEntry =
            handsById.entries.find {
                val hand = it.value
                hand.matchId == matchId && hand.roundNumber == roundNumber && hand.playerId == playerId
            } ?: return false
        handsById.remove(handEntry.key)
        return true
    }

    fun clear() {
        handsById.clear()
        idGenerator.set(1)
    }
}
