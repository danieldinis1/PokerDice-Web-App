package pt.isel.repository

import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.Token
import pt.isel.domain.TokenValidationInformation
import pt.isel.domain.User
import java.time.Instant

/**
 * Repository interface for managing users, extends the generic Repository
 */
interface RepositoryUser : Repository<User> {
    fun createUser(
        name: String,
        passwordValidation: PasswordValidationInformation,
    ): User

    fun getUserByUsername(username: String): User?

    fun getTokenByValidationInfo(tokenValidationInfo: TokenValidationInformation): Pair<User, Token>?

    fun createToken(
        token: Token,
        maxTokens: Int,
    )

    fun updateTokenLastUsed(
        token: Token,
        now: Instant,
    ): Int

    fun awardWinnings(
        userId: Int,
        noPlayers: Int,
        bet: Int,
    )

    fun removeTokenByValidationInfo(tokenValidationInfo: TokenValidationInformation): Int

    fun deductBalanceAndIncrementBets(
        userId: Int,
        amount: Int,
    )
}
