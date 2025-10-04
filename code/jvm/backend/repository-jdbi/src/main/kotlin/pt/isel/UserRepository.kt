package pt.isel

import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.Token
import pt.isel.domain.TokenValidationInformation
import pt.isel.domain.User
import java.time.Instant

interface UserRepository {
    fun getUser(userId: Int): User?

    fun getUser(username: String): User?

    fun getAllUsers(): List<User>

    fun createUser(
        username: String,
        passwordValidationInfo: PasswordValidationInformation, // Change to class Password??
    ): User

    fun getTokenByValidationInfo(tokenValidationInfo: TokenValidationInformation): Pair<User, Token>?

    fun createToken(
        token: Token,
        maxTokens: Int,
    )

    fun updateTokenLastUsed(
        token: Token,
        now: Instant,
    ): Int

    fun removeTokenValidationInfo(tokenValidationInfo: TokenValidationInformation): Int
}
