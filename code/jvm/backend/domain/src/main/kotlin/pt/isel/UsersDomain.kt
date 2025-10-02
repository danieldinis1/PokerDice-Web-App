package pt.isel

import kotlinx.datetime.Instant
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component

@Component
class UsersDomain(
    private val passwordEncoder: PasswordEncoder,
    private val tokenEncoder: TokenEncoder,
    private val config: UsersDomainConfig,
) {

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
        clock: kotlinx.datetime.Clock,
        token: Token,
    ): Boolean {
        val now = clock.now()
        return token.createdAt <= now &&
                (now - token.createdAt) <= config.tokenExpire &&
                (now - token.lastUsedAt) <= config.tokenRollingExpire
    }


}
