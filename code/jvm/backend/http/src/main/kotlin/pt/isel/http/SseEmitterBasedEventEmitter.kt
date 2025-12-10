
package pt.isel.http

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import pt.isel.domain.sse.Event
import pt.isel.domain.sse.EventEmitter

class SseEmitterBasedEventEmitter(
    private val sseEmitter: SseEmitter,
) : EventEmitter {
    override fun emit(event: Event) {
        val sseEvent =
            when (event) {
                is Event.KeepAlive ->
                    SseEmitter
                        .event()
                        .comment(event.timestamp.epochSecond.toString())

                is Event.PlayerJoined ->
                    SseEmitter
                        .event()
                        .name("player-joined")
                        .data(event)

                is Event.PlayerLeft ->
                    SseEmitter
                        .event()
                        .name("player-left")
                        .data(event)

                is Event.LobbyCreated ->
                    SseEmitter
                        .event()
                        .name("lobby-created")
                        .data(event)

                is Event.LobbyStarted ->
                    SseEmitter
                        .event()
                        .name("lobby-started")
                        .data(event)

                is Event.LobbyUpdated ->
                    SseEmitter
                        .event()
                        .name("lobby-updated")
                        .data(event)

                is Event.MatchStarted ->
                    SseEmitter
                        .event()
                        .name("match-started")
                        .data(event)

                is Event.MatchEnded ->
                    SseEmitter
                        .event()
                        .name("match-ended")
                        .data(event)

                is Event.RoundStarted ->
                    SseEmitter
                        .event()
                        .name("round-started")
                        .data(event)

                is Event.RoundEnded ->
                    SseEmitter
                        .event()
                        .name("round-ended")
                        .data(event)

                is Event.PlayerLeave ->
                    SseEmitter
                        .event()
                        .name("player-leave")
                        .data(event)

                is Event.PlaceBet ->
                    SseEmitter
                        .event()
                        .name("place-bet")
                        .data(event)

                is Event.UpdatePlayerBalance ->
                    SseEmitter
                        .event()
                        .name("update-player-balance")
                        .data(event)

                is Event.DiceRolled ->
                    SseEmitter
                        .event()
                        .name("dice-rolled")
                        .data(event)

                is Event.TurnSkipped ->
                    SseEmitter
                        .event()
                        .name("turn-skipped")
                        .data(event)

                is Event.ChangeTurnPlayer ->
                    SseEmitter
                        .event()
                        .name("change-turn-player")
                        .data(event)
            }
        sseEmitter.send(sseEvent)
    }

    override fun onCompletion(callback: () -> Unit) {
        sseEmitter.onCompletion(callback)
    }

    override fun onError(callback: (Throwable) -> Unit) {
        sseEmitter.onError(callback)
    }

    override fun complete() {
        sseEmitter.complete()
    }
}
