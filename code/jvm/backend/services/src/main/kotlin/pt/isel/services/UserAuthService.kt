package pt.isel.services

import jakarta.inject.Named
import org.springframework.security.crypto.password.PasswordEncoder
import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.Token
import pt.isel.domain.TokenEncoder
import pt.isel.domain.TokenExternalInfo
import pt.isel.domain.User
import pt.isel.domain.UsersDomainConfig
import pt.isel.repository.TransactionManager
import java.security.SecureRandom
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.Base64.getUrlDecoder
import java.util.Base64.getUrlEncoder

sealed class UserError {
    data object InsecurePassword : UserError()

    data object InvalidInviteCode : UserError()

    data object InviteExpired : UserError()
}

sealed class TokenCreationError {
    data object UserOrPasswordAreInvalid : TokenCreationError()
}

@Named
class UserAuthService(
    private val passwordEncoder: PasswordEncoder,
    private val tokenEncoder: TokenEncoder,
    private val config: UsersDomainConfig,
    private val trxManager: TransactionManager,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val inviteService: InviteService,
) {
    fun validatePassword(
        password: String,
        validationInfo: PasswordValidationInformation,
    ) = passwordEncoder.matches(
        password,
        validationInfo.validationInfo,
    )

    private fun createPasswordValidationInformation(password: String) =
        PasswordValidationInformation(
            validationInfo = passwordEncoder.encode(password),
        )

    fun isSafePassword(password: String) = password.length > 4

    fun createUser(
        name: String,
        password: String,
        inviteCode: String?,
    ): Either<UserError, User> {
        if (!isSafePassword(password)) {
            return failure(UserError.InsecurePassword)
        }

        if (inviteCode == null) {
            return failure(UserError.InvalidInviteCode)
        }

        val inviteResult = inviteService.validateAndConsumeInvite(inviteCode)
        when (inviteResult) {
            is Failure -> {
                return when (inviteResult.value) {
                    is InviteError.InviteNotFound -> failure(UserError.InvalidInviteCode)
                    is InviteError.InviteExpired -> failure(UserError.InviteExpired)
                    else -> failure(UserError.InvalidInviteCode)
                }
            }
            is Success -> {
            }
        }

        val passwordValidationInfo = createPasswordValidationInformation(password)

        return trxManager.run { trx ->
            val participant = trx.repoUsers.createUser(name, passwordValidationInfo)
            success(participant)
        }
    }

    fun createToken(
        username: String,
        password: String,
    ): Either<TokenCreationError, TokenExternalInfo> {
        if (password.isBlank()) {
            return failure(TokenCreationError.UserOrPasswordAreInvalid)
        }

        return trxManager.run { trx ->
            val user: User =
                trx.repoUsers.getUserByUsername(username)
                    ?: return@run failure(TokenCreationError.UserOrPasswordAreInvalid)

            if (!validatePassword(password, user.passwordValidationInfo)) {
                return@run failure(TokenCreationError.UserOrPasswordAreInvalid)
            }

            val tokenValue = generateTokenValue()
            val now = clock.instant()
            val newToken =
                Token(
                    user.id,
                    tokenEncoder.createValidationInformation(tokenValue),
                    createdAt = now,
                    lastUsedAt = now,
                )

            trx.repoUsers.createToken(newToken, config.maxTokensPerUser)

            Either.Right(TokenExternalInfo(tokenValue, getTokenExpiration(newToken)))
        }
    }

    fun revokeToken(token: String): Boolean {
        val tokenValidationInfo = tokenEncoder.createValidationInformation(token)
        return trxManager.run { trx ->
            trx.repoUsers.removeTokenByValidationInfo(tokenValidationInfo)
            true
        }
    }

    fun getUserByToken(token: String): User? {
        if (!canBeToken(token)) {
            return null
        }
        return trxManager.run { trx ->
            val tokenValidationInfo = tokenEncoder.createValidationInformation(token)
            val userAndToken: Pair<User, Token>? = trx.repoUsers.getTokenByValidationInfo(tokenValidationInfo)
            if (userAndToken != null && isTokenTimeValid(clock, userAndToken.second)) {
                trx.repoUsers.updateTokenLastUsed(userAndToken.second, clock.instant())
                userAndToken.first
            } else {
                null
            }
        }
    }

    fun getUserById(id: Int): User? {
        return trxManager.run { trx ->
            trx.repoUsers.findById(id)
        }
    }

    private fun canBeToken(token: String): Boolean =
        try {
            getUrlDecoder().decode(token).size == config.tokenSize
        } catch (ex: IllegalArgumentException) {
            false
        }

    private fun isTokenTimeValid(
        clock: Clock,
        token: Token,
    ): Boolean {
        val now = clock.instant()
        return token.createdAt <= now &&
            Duration.between(now, token.createdAt) <= config.tokenExpire &&
            Duration.between(now, token.lastUsedAt) <= config.tokenRollingExpire
    }

    private fun generateTokenValue(): String =
        ByteArray(config.tokenSize).let { byteArray ->
            SecureRandom.getInstanceStrong().nextBytes(byteArray)
            getUrlEncoder().encodeToString(byteArray)
        }

    private fun getTokenExpiration(token: Token): Instant {
        val absoluteExpiration = token.createdAt + config.tokenExpire
        val rollingExpiration = token.lastUsedAt + config.tokenRollingExpire
        return if (absoluteExpiration < rollingExpiration) {
            absoluteExpiration
        } else {
            rollingExpiration
        }
    }

    fun addBalance(
        user: User,
        amount: Int,
    ): User {
        require(amount > 0) { "Amount to add must be positive" }
        return trxManager.run { trx ->
            user.balance += amount
            trx.repoUsers.save(user)
            user
        }
    }

    fun getMatchesPlayedCount(userId: Int): Int {
        return trxManager.run { trx ->
            trx.repoMatches.countMatchesByPlayerId(userId)
        }
    }
}
