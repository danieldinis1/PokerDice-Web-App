package pt.isel.domain

import kotlinx.datetime.Instant

data class LobbyInvite (
    val id: Int,
    val inviteValidationInfo: InviteValidationInformation,
    val inviterId: Int,
    val inviteeId: Int,
    val lobbyId: Int,
    val state: String,
    val createdAt: Instant,
)
