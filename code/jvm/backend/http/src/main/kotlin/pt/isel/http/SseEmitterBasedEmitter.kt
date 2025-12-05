package isel.daw.imsystem

import pt.isel.domain.sse.Event
import pt.isel.domain.sse.EventEmitter
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter

class SseEmitterBasedEventEmitter(
    private val sseEmitter: SseEmitter,
) : EventEmitter {
    override fun emit(event: Event) {
        val sseEvent =
            when (event) {
                is Event.Message ->
                    SseEmitter
                        .event()
                        .id(event.id.toString())
                        .name("message")
                        .data(event)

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
