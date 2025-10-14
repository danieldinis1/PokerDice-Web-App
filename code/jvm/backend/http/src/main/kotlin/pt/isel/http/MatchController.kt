package pt.isel.http

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import pt.isel.domain.AuthUser
import pt.isel.domain.game.Match
import pt.isel.http.model.CreateMatchInputModel
import pt.isel.http.model.MatchOutputModel
import pt.isel.http.model.Problem
import pt.isel.services.Either
import pt.isel.services.Failure
import pt.isel.services.MatchError
import pt.isel.services.MatchService
import pt.isel.services.Success

@RestController
class MatchController(private val matchService: MatchService) {
    @PostMapping(Uris.Matches.CREATE)
    fun createMatch(
        @RequestBody input: CreateMatchInputModel,
        user: AuthUser,
    ): ResponseEntity<*> {
        val result: Either<MatchError, Match> =
            matchService.createMatch(
                lobbyId = input.lobbyId,
                currentRound = input.currentRound,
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
                    else ->
                        ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build()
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
}
