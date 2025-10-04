package pt.isel

import kotlinx.datetime.Instant
import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.Token
import pt.isel.domain.TokenValidationInformation
import pt.isel.domain.User

data class UserAndTokenModel(
    val userId: Int,
    val username: String,
    val passwordValidation: PasswordValidationInformation,
    val balance: Int,
    val tokenValidation: TokenValidationInformation,
    val createdAt: Long,
    val lastUsedAt: Long,
) {
    val userAndToken: Pair<User, Token>
        get() =
            Pair(
                User(userId, username, passwordValidation, balance),
                Token(
                    userId,
                    tokenValidation,
                    Instant.fromEpochSeconds(createdAt),
                    Instant.fromEpochSeconds(lastUsedAt),
                ),
            )
}
