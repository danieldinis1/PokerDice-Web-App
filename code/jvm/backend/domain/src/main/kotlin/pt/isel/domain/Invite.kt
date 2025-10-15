package pt.isel.domain

import java.time.Instant

data class Invite(
    val id: Int,
    val code: String,
    val creatorId: Int,
    val createdAt: Instant,
    val expiresAt: Instant,
)
