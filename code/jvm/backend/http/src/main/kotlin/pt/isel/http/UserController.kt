package pt.isel.http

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
    ): ResponseEntity<*> {
        val res = userService.createToken(input.username, input.password)
        return when (res) {
            is Success ->
                ResponseEntity
                    .status(HttpStatus.OK)
                    .body(UserCreateTokenOutputModel(res.value.tokenValue))

            is Failure ->
                when (res.value) {
                    TokenCreationError.UserOrPasswordAreInvalid ->
                        Problem.UserOrPasswordAreInvalid.response(HttpStatus.BAD_REQUEST)
                }
        }
    }

    @PostMapping(Uris.Users.LOGOUT)
    fun logout(user: AuthUser) {
        userService.revokeToken(user.token)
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
                            id = user.id,
                            username = user.username,
                            balance = user.balance,
                            totalBetsPlaced = user.totalBetsPlaced,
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
                    id = updatedUser.id,
                    username = updatedUser.username,
                    balance = updatedUser.balance,
                    totalBetsPlaced = updatedUser.totalBetsPlaced,
                ),
            )
    }

    @GetMapping(Uris.Users.HOME)
    fun userHome(userAuthenticatedUser: AuthUser): ResponseEntity<UserHomeOutputModel> =
        ResponseEntity
            .status(HttpStatus.OK)
            .body(
                UserHomeOutputModel(
                    id = userAuthenticatedUser.user.id,
                    username = userAuthenticatedUser.user.username,
                    balance = userAuthenticatedUser.user.balance,
                    totalBetsPlaced = userAuthenticatedUser.user.totalBetsPlaced,
                ),
            )
}
