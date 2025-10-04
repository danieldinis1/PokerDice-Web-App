package pt.isel

import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.Token
import pt.isel.domain.TokenValidationInformation
import pt.isel.domain.User
import java.time.Instant

data class UserAndTokenModel(
    val id: Int,
    val name: String,
    val email: String,
    val passwordValidation: PasswordValidationInformation,
    val balance: Int,
    val tokenValidation: TokenValidationInformation,
    val createdAt: Long,
    val lastUsedAt: Long,
) {
    val userAndToken: Pair<User, Token>
        get() =
            Pair(
                User(id, name, passwordValidation,balance),
                Token(
                    id,
                    tokenValidation,
                    Instant.ofEpochSecond(createdAt),
                    Instant.ofEpochSecond(lastUsedAt),
                ),
            )
}