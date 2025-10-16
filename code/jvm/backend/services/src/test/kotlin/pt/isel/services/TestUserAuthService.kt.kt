package pt.isel.services

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import pt.isel.domain.PasswordValidationInformation
import pt.isel.repository.TransactionManager
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@SpringJUnitConfig(TestConfig::class)
class TestUserAuthService {
    @Autowired
    private lateinit var service: UserAuthService

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    @Autowired
    private lateinit var trxManager: TransactionManager

    private fun createUniqueInvite(): String {
        val code = "invite_${Random.nextInt(1_000_000)}"
        trxManager.run { trx ->
            val user =
                trx.repoUsers.createUser(
                    name = "test_creator_$code",
                    passwordValidation = PasswordValidationInformation("password"),
                )
            trx.repoInvites.createInvite(
                code = code,
                creatorId = user.id,
                createdAt = Instant.now(),
                expiresAt = Instant.now().plus(7, ChronoUnit.DAYS),
            )
        }
        return code
    }

    @Test
    fun `createUser stores user and encodes password`() {
        val inviteCode = createUniqueInvite()
        val user =
            service.createUser("Alice", "password123", inviteCode).let {
                check(it is Success)
                it.value
            }
        assertEquals("Alice", user.username)
        assertTrue(passwordEncoder.matches("password123", user.passwordValidationInfo.validationInfo))
    }

    @Test
    fun `createToken returns token for valid credentials`() {
        val inviteCode = createUniqueInvite()
        service.createUser("Bob", "secret", inviteCode)
        val tokenInfo =
            service.createToken("Bob", "secret").let {
                check(it is Success)
                it.value
            }
        assertTrue(tokenInfo.tokenValue.isNotEmpty())
        assertTrue(tokenInfo.tokenExpiration.isAfter(Instant.now()))
    }

    @Test
    fun `getUserByToken returns user for valid token`() {
        val inviteCode = createUniqueInvite()
        val user =
            service.createUser("Carol", "pass123", inviteCode).let {
                check(it is Success)
                it.value
            }
        val tokenInfo =
            service.createToken("Carol", "pass123").let {
                check(it is Success)
                it.value
            }
        val found = service.getUserByToken(tokenInfo.tokenValue)
        assertNotNull(found)
        assertEquals(user.id, found.id)
    }

    @Test
    fun `revokeToken removes token`() {
        val inviteCode = createUniqueInvite()
        service.createUser("Dave", "pw123", inviteCode)
        val tokenInfo =
            service.createToken("Dave", "pw123").let {
                check(it is Success)
                it.value
            }
        val revoked = service.revokeToken(tokenInfo.tokenValue)
        assertTrue(revoked)
        val found = service.getUserByToken(tokenInfo.tokenValue)
        assertNull(found)
    }

    @Test
    fun `createToken throws for invalid password`() {
        val inviteCode = createUniqueInvite()
        service.createUser("Eve", "hogrider", inviteCode)
        service.createToken("Eve", "wrongpw").also {
            assertIs<Either.Left<*>>(it)
            assertIs<TokenCreationError.UserOrPasswordAreInvalid>(it.value)
        }
    }

    @Test
    fun `createToken throws for non-existent email`() {
        service.createToken("notfound@isel.pt", "pw").also {
            assertIs<Either.Left<*>>(it)
            assertIs<TokenCreationError.UserOrPasswordAreInvalid>(it.value)
        }
    }

    @Test
    fun `getUserByToken returns null for invalid token`() {
        val result = service.getUserByToken("invalidtoken")
        assertNull(result)
    }
}
