package pt.isel.http

import jakarta.servlet.http.Cookie
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import pt.isel.domain.AuthUser
import pt.isel.domain.User
import pt.isel.http.model.Problem
import pt.isel.http.model.UserAddBalanceInputModel
import pt.isel.http.model.UserCreateTokenInputModel
import pt.isel.http.model.UserCreateTokenOutputModel
import pt.isel.http.model.UserHomeOutputModel
import pt.isel.http.model.UserInput
import pt.isel.http.model.UserOutputModel
import pt.isel.services.Either
import pt.isel.services.Failure
import pt.isel.services.Success
import pt.isel.services.TokenCreationError
import pt.isel.services.UserAuthService
import pt.isel.services.UserError

@RestController
class UserController(
    private val userService: UserAuthService,
) {
    companion object {
        private const val TOKEN_COOKIE_NAME = "token"
        private const val COOKIE_MAX_AGE = 60 * 60 * 24 * 7 // 7 days in seconds
        private const val COOKIE_PATH = "/"
    }
    
    @PostMapping(Uris.Users.CREATE)
    fun createUser(
        @RequestBody userInput: UserInput,
    ): ResponseEntity<*> {
        val result: Either<UserError, User> =
            userService
                .createUser(userInput.name, userInput.password, userInput.inviteCode)

        return when (result) {
            is Success ->
                ResponseEntity
                    .status(HttpStatus.CREATED)
                    .header(
                        "Location",
                        "/api/users/${result.value.id}",
                    ).build<Unit>()

            is Failure ->
                when (result.value) {
                    is UserError.InsecurePassword ->
                        Problem.InsecurePassword.response(
                            HttpStatus.BAD_REQUEST,
                        )
                    is UserError.InvalidInviteCode ->
                        Problem.InvalidInviteCode.response(
                            HttpStatus.BAD_REQUEST,
                        )
                    is UserError.InviteExpired ->
                        Problem.InviteExpired.response(
                            HttpStatus.BAD_REQUEST,
                        )
                }
        }
    }

    @PostMapping(Uris.Users.TOKEN)
    fun token(
        @RequestBody input: UserCreateTokenInputModel,
        response: HttpServletResponse,
    ): ResponseEntity<*> {
        val res = userService.createToken(input.username, input.password)
        return when (res) {
            is Success -> {
                // Set token as HttpOnly cookie
                val cookie = Cookie(TOKEN_COOKIE_NAME, res.value.tokenValue).apply {
                    isHttpOnly = true
                    secure = false // Set to true in production with HTTPS
                    path = COOKIE_PATH
                    maxAge = COOKIE_MAX_AGE
                }
                response.addCookie(cookie)
                
                ResponseEntity
                    .status(HttpStatus.OK)
                    .body(UserCreateTokenOutputModel(res.value.tokenValue))
            }

            is Failure ->
                when (res.value) {
                    TokenCreationError.UserOrPasswordAreInvalid ->
                        Problem.UserOrPasswordAreInvalid.response(HttpStatus.BAD_REQUEST)
                }
        }
    }

    @PostMapping(Uris.Users.LOGOUT)
    fun logout(
        user: AuthUser,
        response: HttpServletResponse,
    ) {
        userService.revokeToken(user.token)
        
        // Clear the cookie
        val cookie = Cookie(TOKEN_COOKIE_NAME, "").apply {
            isHttpOnly = true
            secure = false
            path = COOKIE_PATH
            maxAge = 0 // Delete cookie
        }
        response.addCookie(cookie)
    }

    @GetMapping(Uris.Users.GET_BY_ID)
    fun getById(
        @PathVariable id: String,
    ): ResponseEntity<*> {
        return try {
            val userId = id.toInt()
            val user = userService.getUserById(userId)

            if (user != null) {
                ResponseEntity
                    .status(HttpStatus.OK)
                    .body(
                        UserOutputModel(
                            username = user.username,
                            balance = user.balance,
                        ),
                    )
            } else {
                Problem.UserNotFound.response(HttpStatus.NOT_FOUND)
            }
        } catch (e: NumberFormatException) {
            Problem.UserNotFound.response(HttpStatus.BAD_REQUEST)
        }
    }

    @PutMapping(Uris.Users.ADD_BALANCE)
    fun addBalance(
        @RequestBody input: UserAddBalanceInputModel,
        user: AuthUser,
    ): ResponseEntity<UserOutputModel> {
        val updatedUser = userService.addBalance(user.user, input.amount)

        return ResponseEntity
            .status(HttpStatus.OK)
            .body(
                UserOutputModel(
                    username = updatedUser.username,
                    balance = updatedUser.balance,
                ),
            )
    }

    @GetMapping(Uris.Users.HOME)
    fun userHome(userAuthenticatedUser: AuthUser): ResponseEntity<UserHomeOutputModel> {
        val matchesPlayed = userService.getMatchesPlayedCount(userAuthenticatedUser.user.id)

        return ResponseEntity
            .status(HttpStatus.OK)
            .body(
                UserHomeOutputModel(
                    id = userAuthenticatedUser.user.id,
                    username = userAuthenticatedUser.user.username,
                    balance = userAuthenticatedUser.user.balance,
                    totalBetsPlaced = userAuthenticatedUser.user.totalBetsPlaced,
                    matchesPlayed = matchesPlayed,
                ),
            )
    }
}
