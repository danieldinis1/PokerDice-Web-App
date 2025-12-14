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

data class ListenerInfo(
    val eventEmitter: EventEmitter,
    val userId: Int,
)

@Named
class LobbyEventManager {
    companion object {
        private val logger = LoggerFactory.getLogger(LobbyEventManager::class.java)
    }

    // Important: mutable state on a singleton service
    private val listeners = mutableListOf<ListenerInfo>()
    private val lock = ReentrantLock()

    // A scheduler to send the periodic keep-alive events
    private val scheduler: ScheduledExecutorService =
        Executors.newScheduledThreadPool(1).also {
            it.scheduleAtFixedRate({ keepAlive() }, 2, 2, TimeUnit.SECONDS)
        }

    fun shutdown() {
        logger.info("shutting down lobby event manager")
        scheduler.shutdown()
    }

    fun addEventEmitter(
        listener: EventEmitter,
        userId: Int,
    ) = lock.withLock {
        logger.info("adding listener for user $userId")
        listeners.add(ListenerInfo(listener, userId))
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

    // Notify when a player joins a lobby
    fun notifyPlayerJoined(
        lobbyId: Int,
        playerId: Int,
        playerUsername: String,
        currentPlayers: Int,
        maxPlayers: Int,
        lobbyPlayerIds: List<Int>,
    ) = lock.withLock {
        logger.info("Player $playerUsername joined lobby $lobbyId")
        val event =
            Event.PlayerJoined(
                lobbyId = lobbyId,
                playerId = playerId,
                playerUsername = playerUsername,
                currentPlayers = currentPlayers,
                maxPlayers = maxPlayers,
                timestamp = Instant.now(),
            )
        // Send to all players in the lobby
        sendEventToLobby(event, lobbyPlayerIds)
        // Also send lobby updated to all other users
        sendEventToAll(Event.LobbyUpdated(lobbyId, currentPlayers, maxPlayers, false, Instant.now()))
    }

    // Notify when a player leaves a lobby
    fun notifyPlayerLeft(
        lobbyId: Int,
        playerId: Int,
        playerUsername: String,
        currentPlayers: Int,
        maxPlayers: Int,
        lobbyPlayerIds: List<Int>,
    ) = lock.withLock {
        logger.info("Player $playerUsername left lobby $lobbyId")
        val event =
            Event.PlayerLeft(
                lobbyId = lobbyId,
                playerId = playerId,
                playerUsername = playerUsername,
                currentPlayers = currentPlayers,
                maxPlayers = maxPlayers,
                timestamp = Instant.now(),
            )
        // Send to all players in the lobby
        sendEventToLobby(event, lobbyPlayerIds)
        // Also send lobby updated to all other users
        sendEventToAll(Event.LobbyUpdated(lobbyId, currentPlayers, maxPlayers, false, Instant.now()))
    }

    // Notify when a new lobby is created
    fun notifyNewLobby(
        lobbyId: Int,
        lobbyName: String,
        description: String,
        maxPlayers: Int,
        numberRounds: Int,
        creatorId: Int,
        creatorUsername: String,
    ) = lock.withLock {
        logger.info("New lobby created: $lobbyName (ID: $lobbyId)")
        val event =
            Event.LobbyCreated(
                lobbyId = lobbyId,
                lobbyName = lobbyName,
                description = description,
                maxPlayers = maxPlayers,
                numberRounds = numberRounds,
                creatorId = creatorId,
                creatorUsername = creatorUsername,
                timestamp = Instant.now(),
            )
        sendEventToAll(event)
    }

    // Notify when a lobby starts
    fun notifyLobbyStarted(
        lobbyId: Int,
        matchId: Int,
        lobbyPlayerIds: List<Int>,
    ) = lock.withLock {
        logger.info("Lobby $lobbyId started with match $matchId")
        val event =
            Event.LobbyStarted(
                lobbyId = lobbyId,
                matchId = matchId,
                timestamp = Instant.now(),
            )
        sendEventToLobby(event, lobbyPlayerIds)
        // Also notify all users that lobby status changed
        sendEventToAll(Event.LobbyUpdated(lobbyId, lobbyPlayerIds.size, lobbyPlayerIds.size, true, Instant.now()))
    }

    // Notify when a lobby is deleted (e.g., after match ends or host leaves)
    fun notifyLobbyDeleted(lobbyId: Int) =
        lock.withLock {
            logger.info("Lobby $lobbyId deleted")
            // Send lobby-updated event with currentPlayers = 0 to indicate deletion
            val event =
                Event.LobbyUpdated(
                    lobbyId = lobbyId,
                    currentPlayers = 0,
                    maxPlayers = 0,
                    isStarted = false,
                    timestamp = Instant.now(),
                )
            sendEventToAll(event)
        }

    // Send event to specific lobby players
    private fun sendEventToLobby(
        event: Event,
        lobbyPlayerIds: List<Int>,
    ) {
        logger.info("Sending event to lobby players: $lobbyPlayerIds")
        lobbyPlayerIds.forEach { userId ->
            listeners.find { it.userId == userId }?.eventEmitter?.let { emitter ->
                try {
                    emitter.emit(event)
                } catch (ex: Exception) {
                    logger.error("Exception while sending event to user $userId - ${ex.message}")
                }
            }
        }
    }

    // Send event to all connected users
    private fun sendEventToAll(event: Event) {
        logger.info("Sending event to all listeners: ${listeners.size} total")
        listeners.forEach { listenerInfo ->
            try {
                listenerInfo.eventEmitter.emit(event)
            } catch (ex: Exception) {
                logger.error("Exception while sending event to user ${listenerInfo.userId} - ${ex.message}")
            }
        }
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
