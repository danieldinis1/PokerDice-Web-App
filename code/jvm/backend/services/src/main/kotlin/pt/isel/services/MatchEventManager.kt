package pt.isel.services

import jakarta.inject.Named
import org.slf4j.LoggerFactory
import pt.isel.domain.sse.Event
import pt.isel.domain.sse.EventEmitter
import java.time.Instant
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

data class MatchListenerInfo(
    val eventEmitter: EventEmitter,
    val userId: Int,
    val matchId: Int,
)

@Named
class MatchEventManager {
    companion object {
        private val logger = LoggerFactory.getLogger(MatchEventManager::class.java)
    }

    private val listeners = mutableListOf<MatchListenerInfo>()
    private val lock = ReentrantLock()

    private val scheduler: ScheduledExecutorService =
        Executors.newScheduledThreadPool(1).also {
            it.scheduleAtFixedRate({ keepAlive() }, 2, 2, TimeUnit.SECONDS)
        }

    fun shutdown() {
        logger.info("shutting down match event manager")
        scheduler.shutdown()
    }

    fun addEventEmitter(
        listener: EventEmitter,
        userId: Int,
        matchId: Int,
    ) = lock.withLock {
        logger.info("adding listener for user $userId on match $matchId")
        listeners.add(MatchListenerInfo(listener, userId, matchId))
        listener.onCompletion {
            removeListener(listener)
        }
        listener.onError {
            removeListener(listener)
        }
        listener
    }

    fun getListener(userId: Int) =
        lock.withLock {
            listeners.find { it.userId == userId }?.eventEmitter
        }

    fun logout(listener: EventEmitter) =
        lock.withLock {
            listener.complete()
        }

    fun notifyMatchStarted(
        matchId: Int,
        lobbyId: Int,
        maxRounds: Int,
        matchPlayerIds: List<Int>,
        startPlayerId: Int,
    ) = lock.withLock {
        logger.info("Match $matchId started with player $startPlayerId starting")
        val event =
            Event.MatchStarted(
                matchId = matchId,
                lobbyId = lobbyId,
                maxRounds = maxRounds,
                players = matchPlayerIds,
                startPlayerId = startPlayerId,
                timestamp = Instant.now(),
            )
        sendEventToMatch(event, matchPlayerIds)
    }

    fun notifyMatchEnded(
        matchId: Int,
        lobbyId: Int,
        winnerId: Int?,
        matchPlayerIds: List<Int>,
    ) = lock.withLock {
        logger.info("Match $matchId ended with winner $winnerId")
        val event =
            Event.MatchEnded(
                matchId = matchId,
                lobbyId = lobbyId,
                winnerId = winnerId,
                timestamp = Instant.now(),
            )
        sendEventToMatch(event, matchPlayerIds)
    }

    fun notifyRoundStarted(
        matchId: Int,
        roundNumber: Int,
        startPlayerId: Int,
        currentPlayerIds: List<Int>,
        matchPlayerIds: List<Int>,
    ) = lock.withLock {
        logger.info("Round $roundNumber started in match $matchId with player $startPlayerId")
        val event =
            Event.RoundStarted(
                matchId = matchId,
                roundNumber = roundNumber,
                startPlayerId = startPlayerId,
                currentPlayers = currentPlayerIds,
                timestamp = Instant.now(),
            )
        sendEventToMatch(event, matchPlayerIds)
    }

    fun notifyChangeTurnPlayer(
        matchId: Int,
        roundNumber: Int,
        nextPlayerId: Int,
        matchPlayerIds: List<Int>,
    ) = lock.withLock {
        logger.info("Turn changed to player $nextPlayerId in match $matchId round $roundNumber")
        val event =
            Event.ChangeTurnPlayer(
                matchId = matchId,
                roundNumber = roundNumber,
                nextPlayerId = nextPlayerId,
                timestamp = Instant.now(),
            )
        sendEventToMatch(event, matchPlayerIds)
    }

    fun notifyRoundEnded(
        matchId: Int,
        roundNumber: Int,
        roundWinnerId: Int,
        matchPlayerIds: List<Int>,
    ) = lock.withLock {
        logger.info("Round $roundNumber in match $matchId ended with winner $roundWinnerId")
        val event =
            Event.RoundEnded(
                matchId = matchId,
                roundNumber = roundNumber,
                roundWinnerId = roundWinnerId,
                timestamp = Instant.now(),
            )
        sendEventToMatch(event, matchPlayerIds)
    }

    fun notifyPlayerLeave(
        matchId: Int,
        playerId: Int,
        matchPlayerIds: List<Int>,
    ) = lock.withLock {
        logger.info("Player $playerId left match $matchId")
        val event =
            Event.PlayerLeave(
                matchId = matchId,
                playerId = playerId,
                timestamp = Instant.now(),
            )
        sendEventToMatch(event, matchPlayerIds)
    }

    fun notifyPlaceBet(
        matchId: Int,
        playerId: Int,
        betAmount: Int,
        matchPlayerIds: List<Int>,
    ) = lock.withLock {
        logger.info("Player $playerId placed bet $betAmount in match $matchId")
        val event =
            Event.PlaceBet(
                matchId = matchId,
                playerId = playerId,
                betAmount = betAmount,
                timestamp = Instant.now(),
            )
        sendEventToMatch(event, matchPlayerIds)
    }

    fun notifyUpdatePlayerBalance(
        matchId: Int,
        playerId: Int,
        oldBalance: Int,
        newBalance: Int,
        matchPlayerIds: List<Int>,
    ) = lock.withLock {
        logger.info("Player $playerId balance updated from $oldBalance to $newBalance in match $matchId")
        val event =
            Event.UpdatePlayerBalance(
                matchId = matchId,
                playerId = playerId,
                oldBalance = oldBalance,
                newBalance = newBalance,
                timestamp = Instant.now(),
            )
        sendEventToMatch(event, matchPlayerIds)
    }

    private fun sendEventToMatch(
        event: Event,
        matchPlayerIds: List<Int>,
    ) {
        val matchId =
            when (event) {
                is Event.MatchStarted -> event.matchId
                is Event.MatchEnded -> event.matchId
                is Event.RoundStarted -> event.matchId
                is Event.RoundEnded -> event.matchId
                is Event.DiceRolled -> event.matchId
                is Event.TurnSkipped -> event.matchId
                is Event.PlaceBet -> event.matchId
                is Event.UpdatePlayerBalance -> event.matchId
                is Event.ChangeTurnPlayer -> event.matchId
                is Event.PlayerLeave -> event.matchId
                else -> null
            }

        logger.info("Sending event to match $matchId players: $matchPlayerIds")
        matchPlayerIds.forEach { userId ->
            listeners.find { it.userId == userId && it.matchId == matchId }?.eventEmitter?.let { emitter ->
                try {
                    emitter.emit(event)
                } catch (ex: Exception) {
                    logger.error("Exception while sending event to user $userId in match $matchId - ${ex.message}")
                }
            }
        }
    }

    fun notifyDiceRolled(
        matchId: Int,
        playerId: Int,
        dices: List<String>,
        rollsRemaining: Int,
        handRank: Int,
        matchPlayerIds: List<Int>,
    ) = lock.withLock {
        logger.info("Player $playerId rolled in match $matchId")
        val event =
            Event.DiceRolled(
                matchId = matchId,
                playerId = playerId,
                diceValues = dices,
                rollsRemaining = rollsRemaining,
                handRank = handRank,
                timestamp = Instant.now(),
            )
        sendEventToMatch(event, matchPlayerIds)
    }

    fun notifyTurnSkipped(
        matchId: Int,
        playerId: Int,
        matchPlayerIds: List<Int>,
    ) = lock.withLock {
        logger.info("Player $playerId skipped turn in match $matchId")
        val event =
            Event.TurnSkipped(
                matchId = matchId,
                playerId = playerId,
                timestamp = Instant.now(),
            )
        sendEventToMatch(event, matchPlayerIds)
    }

    private fun removeListener(listener: EventEmitter) =
        lock.withLock {
            val removed = listeners.removeIf { it.eventEmitter == listener }
            if (removed) {
                logger.info("Listener removed, ${listeners.size} remaining")
            }
        }

    private fun keepAlive() =
        lock.withLock {
            val keepAliveEvent = Event.KeepAlive(Instant.now())
            listeners.forEach {
                try {
                    it.eventEmitter.emit(keepAliveEvent)
                } catch (ex: Exception) {
                    logger.debug("Exception during keep-alive for user ${it.userId} - ${ex.message}")
                }
            }
        }
}
