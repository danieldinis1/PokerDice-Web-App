package pt.isel.http

import org.springframework.http.HttpStatus
import org.springframework.http.MediaType // Import needed
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter // Import needed
import pt.isel.domain.AuthUser
import pt.isel.domain.game.Match
import pt.isel.http.model.CreateMatchInputModel
import pt.isel.http.model.HoldInputModel
import pt.isel.http.model.MatchOutputModel
import pt.isel.http.model.Problem
import pt.isel.services.Either
import pt.isel.services.Failure
import pt.isel.services.HandsError
import pt.isel.services.HandsService
import pt.isel.services.MatchError
import pt.isel.services.MatchEventManager
import pt.isel.services.MatchService
import pt.isel.services.Success

@RestController
class MatchController(
    private val matchService: MatchService,
    private val handsService: HandsService,
    private val matchEventManager: MatchEventManager,
) {
    @GetMapping(Uris.Matches.LISTEN, produces = [MediaType.TEXT_EVENT_STREAM_VALUE])
    fun listen(
        @PathVariable matchId: String,
        user: AuthUser,
    ): SseEmitter {
        return try {
            val matchIdInt = matchId.toInt()
            
            val match = matchService.getMatchById(matchIdInt)
            if (match == null) {
                throw IllegalArgumentException("Match not found")
            }
            
            val sseEmitter = SseEmitter(Long.MAX_VALUE)
            val eventEmitter = SseEmitterBasedEventEmitter(sseEmitter)

            matchEventManager.addEventEmitter(eventEmitter, user.user.id, matchIdInt)

            sseEmitter
        } catch (e: NumberFormatException) {
            throw IllegalArgumentException("Invalid match ID")
        }
    }

    @PostMapping(Uris.Matches.CREATE)
    fun createMatch(
        @RequestBody input: CreateMatchInputModel,
    ): ResponseEntity<*> {
        val result: Either<MatchError, Match> =
            matchService.createMatch(
                lobbyId = input.lobbyId,
                currentRound = 1,
                maxRounds = input.maxRounds,
            )
        return when (result) {
            is Success ->
                ResponseEntity
                    .status(HttpStatus.CREATED)
                    .header(
                        "Location",
                        "/api/matches/${result.value.id}",
                    ).body(
                        result.value,
                    )

            is Failure ->
                when (result.value) {
                    MatchError.InvalidNumberOfRounds ->
                        Problem.InvalidNumberOfRounds.response(HttpStatus.BAD_REQUEST)
                    MatchError.InvalidMaxRounds ->
                        Problem.InvalidMaxRounds.response(HttpStatus.BAD_REQUEST)
                    MatchError.MatchNotFound ->
                        Problem.MatchNotFound.response(HttpStatus.NOT_FOUND)
                    MatchError.InsufficientPlayers ->
                        Problem.InsufficientPlayers.response(HttpStatus.BAD_REQUEST)
                    MatchError.LobbyNotFound ->
                        Problem.LobbyNotFound.response(HttpStatus.NOT_FOUND)
                }
        }
    }

    @GetMapping(Uris.Matches.GET_BY_ID)
    fun getMatchById(
        @PathVariable id: String,
    ): ResponseEntity<*> {
        return try {
            val matchId = id.toInt()
            val match = matchService.getMatchById(matchId)
            if (match != null) {
                ResponseEntity
                    .status(HttpStatus.OK)
                    .body(
                        MatchOutputModel(
                            id = match.id,
                            lobbyId = match.lobbyId,
                            currentRound = match.currentRound,
                            maxRounds = match.maxRounds,
                            winnerId = match.winnerId,
                        ),
                    )
            } else {
                Problem.MatchNotFound.response(HttpStatus.NOT_FOUND)
            }
        } catch (e: NumberFormatException) {
            Problem.MatchNotFound.response(HttpStatus.BAD_REQUEST)
        }
    }

    @PostMapping(Uris.Matches.ROLL_DICE)
    fun rollDice(
        @PathVariable matchId: String,
        @PathVariable roundNumber: String,
        @RequestBody dicesToRoll: HoldInputModel,
        user: AuthUser,
    ): ResponseEntity<*> {
        return try {
            val matchIdInt = matchId.toInt()
            val roundNumberInt = roundNumber.toInt()

            val result: Either<HandsError, *> =
                handsService.rollDiceForPlayer(matchIdInt, roundNumberInt, user.user.id, dicesToRoll.values)

            when (result) {
                is Success ->
                    ResponseEntity
                        .status(HttpStatus.OK)
                        .body(result.value)

                is Failure ->
                    when (result.value) {
                        HandsError.MatchNotFound ->
                            Problem.MatchNotFound.response(HttpStatus.NOT_FOUND)
                        HandsError.RoundNotFound ->
                            Problem.RoundNotFound.response(HttpStatus.NOT_FOUND)
                        HandsError.PlayerNotFound ->
                            Problem.PlayerNotFound.response(HttpStatus.NOT_FOUND)
                        HandsError.NotPlayerTurn ->
                            Problem.NotPlayerTurn.response(HttpStatus.FORBIDDEN)
                        HandsError.HandNotFound ->
                            Problem.HandNotFound.response(HttpStatus.NOT_FOUND)
                        HandsError.NoRollsRemaining ->
                            Problem.NoRollsRemaining.response(HttpStatus.BAD_REQUEST)
                        HandsError.PlayerNotInMatch ->
                            Problem.PlayerNotInMatch.response(HttpStatus.FORBIDDEN)
                        HandsError.RoundAlreadyFinished ->
                            Problem.RoundAlreadyFinished.response(HttpStatus.BAD_REQUEST)
                    }
            }
        } catch (e: NumberFormatException) {
            Problem.InvalidMatchOrRoundNumber.response(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping(Uris.Matches.GET_HANDS)
    fun getHandsInRound(
        @PathVariable matchId: String,
        @PathVariable roundNumber: String,
    ): ResponseEntity<*> {
        return try {
            val matchIdInt = matchId.toInt()
            val roundNumberInt = roundNumber.toInt()

            val result = handsService.getAllHandsInRound(matchIdInt, roundNumberInt)

            when (result) {
                is Success ->
                    ResponseEntity
                        .status(HttpStatus.OK)
                        .body(result.value)

                is Failure ->
                    when (result.value) {
                        HandsError.MatchNotFound ->
                            Problem.MatchNotFound.response(HttpStatus.NOT_FOUND)
                        HandsError.RoundNotFound ->
                            Problem.RoundNotFound.response(HttpStatus.NOT_FOUND)
                        else ->
                            ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build()
                    }
            }
        } catch (e: NumberFormatException) {
            Problem.InvalidMatchOrRoundNumber.response(HttpStatus.BAD_REQUEST)
        }
    }

    @PostMapping(Uris.Matches.SKIP_TURN)
    fun skipTurn(
        @PathVariable matchId: String,
        @PathVariable roundNumber: String,
        user: AuthUser,
    ): ResponseEntity<*> {
        return try {
            val matchIdInt = matchId.toInt()
            val roundNumberInt = roundNumber.toInt()

            val result = handsService.skipTurn(matchIdInt, roundNumberInt, user.user.id)

            when (result) {
                is Success ->
                    ResponseEntity
                        .status(HttpStatus.OK)
                        .body(mapOf("message" to result.value))

                is Failure ->
                    when (result.value) {
                        HandsError.MatchNotFound ->
                            Problem.MatchNotFound.response(HttpStatus.NOT_FOUND)
                        HandsError.RoundNotFound ->
                            Problem.RoundNotFound.response(HttpStatus.NOT_FOUND)
                        HandsError.PlayerNotFound ->
                            Problem.PlayerNotFound.response(HttpStatus.NOT_FOUND)
                        HandsError.NotPlayerTurn ->
                            Problem.NotPlayerTurn.response(HttpStatus.FORBIDDEN)
                        HandsError.PlayerNotInMatch ->
                            Problem.PlayerNotInMatch.response(HttpStatus.FORBIDDEN)
                        HandsError.RoundAlreadyFinished ->
                            Problem.RoundAlreadyFinished.response(HttpStatus.BAD_REQUEST)
                        else ->
                            ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build()
                    }
            }
        } catch (e: NumberFormatException) {
            Problem.InvalidMatchOrRoundNumber.response(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping(Uris.Matches.GET_TURN)
    fun getCurrentTurn(
        @PathVariable matchId: String,
        @PathVariable roundNumber: String,
    ): ResponseEntity<*> {
        return try {
            val matchIdInt = matchId.toInt()
            val roundNumberInt = roundNumber.toInt()

            val result = handsService.getCurrentTurnInfo(matchIdInt, roundNumberInt)

            when (result) {
                is Success ->
                    ResponseEntity
                        .status(HttpStatus.OK)
                        .body(result.value)

                is Failure ->
                    when (result.value) {
                        HandsError.MatchNotFound ->
                            Problem.MatchNotFound.response(HttpStatus.NOT_FOUND)
                        HandsError.RoundNotFound ->
                            Problem.RoundNotFound.response(HttpStatus.NOT_FOUND)
                        else ->
                            ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build()
                    }
            }
        } catch (e: NumberFormatException) {
            Problem.InvalidMatchOrRoundNumber.response(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping(Uris.Matches.GET_PLAYERS)
    fun getPlayersInMatchInfo(
        @PathVariable matchId: String,
        @PathVariable roundId: String,
    ): ResponseEntity<*> {
        return try {
            val matchIdInt = matchId.toInt()
            val roundIdInt = roundId.toInt()
            val playersInfo = matchService.getPlayersInMatchInfo(matchIdInt,roundIdInt)
            ResponseEntity
                .status(HttpStatus.OK)
                .body(playersInfo)
        } catch (e: NumberFormatException) {
            Problem.MatchNotFound.response(HttpStatus.BAD_REQUEST)
        }
    }
}
