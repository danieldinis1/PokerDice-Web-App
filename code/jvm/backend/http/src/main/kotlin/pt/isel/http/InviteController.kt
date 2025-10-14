package pt.isel.http

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RestController
import pt.isel.domain.AuthUser
import pt.isel.http.model.CreateInviteOutputModel
import pt.isel.http.model.InviteOutputModel
import pt.isel.services.Failure
import pt.isel.services.InviteError
import pt.isel.services.InviteService
import pt.isel.services.Success

@RestController
class InviteController(
    private val inviteService: InviteService,
) {
    @PostMapping(Uris.Invites.CREATE)
    fun createInvite(user: AuthUser): ResponseEntity<*> {
        val result = inviteService.createInvite(user.user.id)

        return when (result) {
            is Success ->
                ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(
                        CreateInviteOutputModel(
                            InviteOutputModel(
                                id = result.value.id,
                                code = result.value.code,
                                creatorId = result.value.creatorId,
                                createdAt = result.value.createdAt,
                                expiresAt = result.value.expiresAt,
                            ),
                        ),
                    )

            is Failure ->
                when (result.value) {
                    is InviteError.InviteCodeAlreadyExists ->
                        ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build<Unit>()
                    else ->
                        ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build<Unit>()
                }
        }
    }

    @GetMapping(Uris.Invites.GET_MY_INVITES)
    fun getMyInvites(user: AuthUser): ResponseEntity<List<InviteOutputModel>> {
        val invites = inviteService.getInvitesByCreator(user.user.id)

        val inviteOutputs =
            invites.map { invite ->
                InviteOutputModel(
                    id = invite.id,
                    code = invite.code,
                    creatorId = invite.creatorId,
                    createdAt = invite.createdAt,
                    expiresAt = invite.expiresAt,
                )
            }

        return ResponseEntity
            .status(HttpStatus.OK)
            .body(inviteOutputs)
    }
}
