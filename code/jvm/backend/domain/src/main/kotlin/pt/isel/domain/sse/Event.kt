package pt.isel.domain.sse

import kotlinx.datetime.Instant

sealed interface Event {
    data class Message(
        val id: Int,
        val username: String,
        val content: String,
        val channelName: String,
        val channelId: Int,
        val createdAt: String,
    ) : Event

    data class KeepAlive(
        val timestamp: Instant,
    ) : Event
}
