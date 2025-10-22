package pt.isel.http.model

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import java.net.URI

private const val MEDIA_TYPE = "application/problem+json"
private const val PROBLEM_URI_PATH =
    "https://github.com/isel-leic-daw/2025-daw-leic51d-2025-leic51d-07/tree/main/docs/problems"

sealed class Problem(
    typeUri: URI,
) {
    @Suppress("unused")
    val type = typeUri.toString()
    val title = typeUri.toString().split("/").last()

    fun response(status: HttpStatus): ResponseEntity<Any> =
        ResponseEntity
            .status(status)
            .header("Content-Type", MEDIA_TYPE)
            .body(this)

    data object InsecurePassword : Problem(URI("$PROBLEM_URI_PATH/insecure-password"))

    data object UserOrPasswordAreInvalid : Problem(URI("$PROBLEM_URI_PATH/user-or-password-are-invalid"))

    data object UserNotFound : Problem(URI("$PROBLEM_URI_PATH/user-not-found"))

    data object InvalidNumberOfRounds : Problem(URI("$PROBLEM_URI_PATH/invalid-number-of-rounds"))

    data object InvalidMaxPlayers : Problem(URI("$PROBLEM_URI_PATH/invalid-max-players"))

    data object LobbyNotFound : Problem(URI("$PROBLEM_URI_PATH/lobby-not-found"))

    data object LobbyFull : Problem(URI("$PROBLEM_URI_PATH/lobby-full"))

    data object LobbyGameInProgress : Problem(URI("$PROBLEM_URI_PATH/lobby-game-in-progress"))

    data object PlayerAlreadyInLobby : Problem(URI("$PROBLEM_URI_PATH/player-already-in-lobby"))

    data object PlayerNotInLobby : Problem(URI("$PROBLEM_URI_PATH/player-not-in-lobby"))

    data object InvalidInviteCode : Problem(URI("$PROBLEM_URI_PATH/invalid-invite-code"))

    data object InviteExpired : Problem(URI("$PROBLEM_URI_PATH/invite-expired"))

    data object InvalidRequestContent : Problem(URI("$PROBLEM_URI_PATH/invalid-request-content"))

    data object InvalidMaxRounds : Problem(URI("$PROBLEM_URI_PATH/invalid-max-rounds"))

    data object MatchNotFound : Problem(URI("$PROBLEM_URI_PATH/match-not-found"))

    data object RoundNotFound : Problem(URI("$PROBLEM_URI_PATH/round-not-found"))

    data object PlayerNotFound : Problem(URI("$PROBLEM_URI_PATH/player-not-found"))

    data object NotPlayerTurn : Problem(URI("$PROBLEM_URI_PATH/not-player-turn"))

    data object HandNotFound : Problem(URI("$PROBLEM_URI_PATH/hand-not-found"))

    data object NoRollsRemaining : Problem(URI("$PROBLEM_URI_PATH/no-rolls-remaining"))

    data object InvalidMatchOrRoundNumber : Problem(URI("$PROBLEM_URI_PATH/invalid-match-or-round-number"))

    data object PlayerNotInMatch : Problem(URI("$PROBLEM_URI_PATH/player-not-in-match"))

    data object InsufficientBalance : Problem(URI("$PROBLEM_URI_PATH/insufficient-balance"))

    data object InsufficientPlayers : Problem(URI("$PROBLEM_URI_PATH/insufficient-players"))

    data object RoundAlreadyFinished : Problem(URI("$PROBLEM_URI_PATH/round-already-finished"))
}
