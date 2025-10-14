package pt.isel.http.model

import java.time.Instant

data class InviteOutputModel(
    val id: Int,
    val code: String,
    val creatorId: Int,
    val createdAt: Instant,
    val expiresAt: Instant,
)

data class CreateInviteOutputModel(
    val invite: InviteOutputModel,
)
