package pt.isel.domain

import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.Duration
import java.time.Instant

@Component
class UsersDomain(
    private val passwordEncoder: PasswordEncoder,
    private val tokenEncoder: TokenEncoder,
    private val config: UsersDomainConfig,
) {
    companion object {
        private const val USERNAME_REGEX = "^[a-zA-Z0-9_]{3,64}\$"
        private const val PASSWORD_MINIMUM_LENGTH = 8
        private const val PASSWORD_REGEX = "^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d@\$!%*?&]{$PASSWORD_MINIMUM_LENGTH,}\$"
    }

    val maxTokenPerUser: Int
        get() = config.maxTokensPerUser

    fun isValidUsername(username: String): Boolean = USERNAME_REGEX.toRegex().matches(username)

    fun isSafePassword(password: String): Boolean = PASSWORD_REGEX.toRegex().matches(password)

    fun createValidationInformation(token: String) = tokenEncoder.createValidationInformation(token)

    fun createValidationInformationPassword(password: String) =
        PasswordValidationInformation(
            validationInfo = passwordEncoder.encode(password),
        )

    fun validatePassword(
        password: String,
        validationInfo: String,
    ) = passwordEncoder.matches(
        password,
        validationInfo,
    )

    fun generateTokenValue(): String =
        ByteArray(config.tokenSize).let { byteArray ->
            java.security.SecureRandom.getInstanceStrong().nextBytes(byteArray)
            java.util.Base64.getUrlEncoder().encodeToString(byteArray)
        }

    fun getTokenExpiration(token: Token): Instant {
        val absoluteExpiration = token.createdAt + config.tokenExpire
        val rollingExpiration = token.lastUsedAt + config.tokenRollingExpire
        return if (absoluteExpiration < rollingExpiration) {
            absoluteExpiration
        } else {
            rollingExpiration
        }
    }

    fun isTokenTimeValid(
        clock: Clock,
        token: Token,
    ): Boolean {
        val now = Instant.now(clock) // Corrigido para usar Instant.now(clock)
        return token.createdAt <= now &&
            Duration.between(token.createdAt, now) <= config.tokenExpire &&
            Duration.between(token.lastUsedAt, now) <= config.tokenRollingExpire
    }
}
