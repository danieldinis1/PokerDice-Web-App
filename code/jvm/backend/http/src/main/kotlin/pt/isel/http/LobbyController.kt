package pt.isel.http

import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import pt.isel.domain.AuthUser
import pt.isel.domain.Lobby
import pt.isel.http.model.CreateLobbyInputModel
import pt.isel.http.model.LobbyOutputModel
import pt.isel.http.model.Problem
import pt.isel.services.Either
import pt.isel.services.Failure
import pt.isel.services.LobbyError
import pt.isel.services.LobbyEventManager
import pt.isel.services.LobbyService
import pt.isel.services.Success

@RestController
class LobbyController(
    private val lobbyService: LobbyService,
    private val lobbyEventManager: LobbyEventManager,
) {
    @PostMapping(Uris.Lobbies.CREATE)
    fun createLobby(
        @RequestBody input: CreateLobbyInputModel,
        user: AuthUser,
    ): ResponseEntity<*> {
        val result: Either<LobbyError, Lobby> =
            lobbyService.createLobby(
                hostId = user.user.id,
                description = input.description,
                numberRounds = input.numberRounds,
                maxPlayers = input.maxPlayers,
            )

        return when (result) {
            is Success ->
                ResponseEntity
                    .status(HttpStatus.CREATED)
                    .header(
                        "Location",
                        "/api/lobbies/${result.value.id}",
                    ).body(
                        LobbyOutputModel(
                            id = result.value.id,
                            hostId = result.value.hostId,
                            description = result.value.description,
                            numberRounds = result.value.numberRounds,
                            maxPlayers = result.value.maxPlayers,
                            numberOfPlayers = result.value.numberOfPlayers,
                            isStarted = result.value.isStarted,
                            matchId = result.value.matchId,
                        ),
                    )

            is Failure ->
                when (result.value) {
                    LobbyError.InvalidNumberOfRounds ->
                        Problem.InvalidNumberOfRounds.response(HttpStatus.BAD_REQUEST)

                    LobbyError.InvalidMaxPlayers ->
                        Problem.InvalidMaxPlayers.response(HttpStatus.BAD_REQUEST)

                    LobbyError.InsufficientBalance ->
                        Problem.InsufficientBalance.response(HttpStatus.BAD_REQUEST)

                    else ->
                        ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build()
                }
        }
    }

    @GetMapping(Uris.Lobbies.LISTEN, produces = [MediaType.TEXT_EVENT_STREAM_VALUE])
    fun listen(user: AuthUser): SseEmitter {
        val sseEmitter = SseEmitter(Long.MAX_VALUE)
        val eventEmitter = SseEmitterBasedEventEmitter(sseEmitter)

        lobbyEventManager.addEventEmitter(eventEmitter, user.user.id)

        return sseEmitter
    }

    @GetMapping(Uris.Lobbies.GET_BY_ID)
    fun getLobbyById(
        @PathVariable id: String,
    ): ResponseEntity<*> {
        return try {
            val lobbyId = id.toInt()
            val lobby = lobbyService.getLobbyById(lobbyId)

            if (lobby != null) {
                ResponseEntity
                    .status(HttpStatus.OK)
                    .body(
                        LobbyOutputModel(
                            id = lobby.id,
                            hostId = lobby.hostId,
                            description = lobby.description,
                            numberRounds = lobby.numberRounds,
                            maxPlayers = lobby.maxPlayers,
                            numberOfPlayers = lobby.numberOfPlayers,
                            isStarted = lobby.isStarted,
                            matchId = lobby.matchId,
                        ),
                    )
            } else {
                Problem.LobbyNotFound.response(HttpStatus.NOT_FOUND)
            }
        } catch (e: NumberFormatException) {
            Problem.LobbyNotFound.response(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping(Uris.Lobbies.GET_ALL)
    fun getAllLobbies(): ResponseEntity<List<LobbyOutputModel>> {
        val lobbies = lobbyService.getAllLobbies()

        val lobbyOutputs =
            lobbies.map { lobby ->
                LobbyOutputModel(
                    id = lobby.id,
                    hostId = lobby.hostId,
                    description = lobby.description,
                    numberRounds = lobby.numberRounds,
                    maxPlayers = lobby.maxPlayers,
                    numberOfPlayers = lobby.numberOfPlayers,
                    isStarted = lobby.isStarted,
                    matchId = lobby.matchId,
                )
            }

        return ResponseEntity
            .status(HttpStatus.OK)
            .body(lobbyOutputs)
    }

    @PostMapping(Uris.Lobbies.JOIN)
    fun joinLobby(
        @PathVariable id: String,
        user: AuthUser,
    ): ResponseEntity<*> {
        return try {
            val lobbyId = id.toInt()
            val result = lobbyService.joinLobby(lobbyId, user.user.id)

            when (result) {
                is Success ->
                    ResponseEntity
                        .status(HttpStatus.OK)
                        .body(mapOf("message" to "Successfully joined lobby"))

                is Failure ->
                    when (result.value) {
                        is LobbyError.LobbyNotFound ->
                            Problem.LobbyNotFound.response(HttpStatus.NOT_FOUND)

                        is LobbyError.LobbyFull ->
                            Problem.LobbyFull.response(HttpStatus.CONFLICT)

                        is LobbyError.PlayerAlreadyInLobby ->
                            Problem.PlayerAlreadyInLobby.response(HttpStatus.CONFLICT)
                        is LobbyError.LobbyGameInProgress ->
                            Problem.LobbyGameInProgress.response(HttpStatus.CONFLICT)
                        is LobbyError.InsufficientBalance ->
                            Problem.InsufficientBalance.response(HttpStatus.BAD_REQUEST)
                        else ->
                            ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build()
                    }
            }
        } catch (e: NumberFormatException) {
            Problem.LobbyNotFound.response(HttpStatus.BAD_REQUEST)
        }
    }

    @PostMapping(Uris.Lobbies.LEAVE)
    fun leaveLobby(
        @PathVariable id: String,
        user: AuthUser,
    ): ResponseEntity<*> {
        return try {
            val lobbyId = id.toInt()
            val result = lobbyService.leaveLobby(lobbyId, user.user.id)

            when (result) {
                is Success ->
                    ResponseEntity
                        .status(HttpStatus.OK)
                        .body(mapOf("message" to "Successfully left lobby"))

                is Failure ->
                    when (result.value) {
                        is LobbyError.LobbyNotFound ->
                            Problem.LobbyNotFound.response(HttpStatus.NOT_FOUND)

                        is LobbyError.PlayerNotInLobby ->
                            Problem.PlayerNotInLobby.response(HttpStatus.CONFLICT)

                        else ->
                            ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build()
                    }
            }
        } catch (e: NumberFormatException) {
            Problem.LobbyNotFound.response(HttpStatus.BAD_REQUEST)
        }
    }
}
