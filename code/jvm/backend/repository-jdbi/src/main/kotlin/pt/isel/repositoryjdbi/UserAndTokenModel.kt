package pt.isel.repositoryjdbi

import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.Token
import pt.isel.domain.TokenValidationInformation
import pt.isel.domain.User
import java.time.Instant

data class UserAndTokenModel(
    val userId: Int,
    val username: String,
    val passwordValidation: PasswordValidationInformation,
    val balance: Int,
    val totalBetsPlaced: Int,
    val tokenValidation: TokenValidationInformation,
    val createdAt: Long,
    val lastUsedAt: Long,
) {
    val userAndToken: Pair<User, Token>
        get() =
            Pair(
                User(userId, username, passwordValidation, balance, totalBetsPlaced),
                Token(
                    userId,
                    tokenValidation,
                    Instant.ofEpochSecond(createdAt),
                    Instant.ofEpochSecond(lastUsedAt),
                ),
            )
}
