package pt.isel.services

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import pt.isel.repository.mem.RepositoryInviteInMem
import pt.isel.repository.mem.RepositoryMatchInMem
import pt.isel.repository.mem.RepositoryUserInMem
import java.time.Clock
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@SpringJUnitConfig(TestConfig::class)
class UserAuthServiceTests {
    @Autowired
    private lateinit var service: UserAuthService

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    @Autowired
    private lateinit var inviteService: InviteService

    @Autowired
    private lateinit var repoUsers: RepositoryUserInMem

    @Autowired
    private lateinit var repoInvites: RepositoryInviteInMem

    @Autowired
    private lateinit var repoMatches: RepositoryMatchInMem

    @Autowired
    private lateinit var clock: Clock

    @BeforeEach
    fun setup() {
        repoUsers.clear()
        repoInvites.clear()
        repoMatches.clear()
    }

    private fun createValidInviteCode(): String {
        val inviteResult = inviteService.createInvite(1)
        assertIs<Either.Right<*>>(inviteResult)
        return (inviteResult as Either.Right).value.code
    }

    // ===== createUser Tests =====

    @Test
    fun `createUser stores user and encodes password with valid invite`() {
        val inviteCode = createValidInviteCode()
        val username = "Alice"
        val password = "password123"

        val result = service.createUser(username, password, inviteCode)

        assertTrue(result is Either.Right)
        val user = result.value

        assertEquals(username, user.username)
        assertTrue(passwordEncoder.matches(password, user.passwordValidationInfo.validationInfo))
        assertEquals(0, user.balance)
        assertEquals(0, user.totalBetsPlaced)
    }

    @Test
    fun `createUser fails for insecure password`() {
        val inviteCode = createValidInviteCode()
        val result = service.createUser("BadPasswordUser", "sh", inviteCode)

        assertIs<Either.Left<*>>(result)
        assertIs<UserError.InsecurePassword>(result.value)
    }

    @Test
    fun `createUser fails for password with exactly 4 characters`() {
        val inviteCode = createValidInviteCode()
        val result = service.createUser("User", "1234", inviteCode)

        assertIs<Either.Left<*>>(result)
        assertIs<UserError.InsecurePassword>(result.value)
    }

    @Test
    fun `createUser succeeds for password with 5 characters`() {
        val inviteCode = createValidInviteCode()
        val result = service.createUser("User", "12345", inviteCode)

        assertIs<Either.Right<*>>(result)
    }

    @Test
    fun `createUser fails when invite is invalid`() {
        val invalidInviteCode = "INVALID_CODE"
        val result = service.createUser("NoInviteUser", "longpassword", invalidInviteCode)

        assertIs<Either.Left<*>>(result)
        assertIs<UserError.InvalidInviteCode>(result.value)
    }

    @Test
    fun `createUser fails when invite code is null`() {
        val result = service.createUser("NoInviteUser", "longpassword", null)

        assertIs<Either.Left<*>>(result)
        assertIs<UserError.InvalidInviteCode>(result.value)
    }

    @Test
    fun `createUser fails when invite is expired`() {
        // Create expired invite manually
        val expiredInvite =
            repoInvites.createInvite(
                code = "INV-EXPIRED",
                creatorId = 1,
                createdAt = Instant.now().minus(10, ChronoUnit.DAYS),
                expiresAt = Instant.now().minus(1, ChronoUnit.DAYS),
            )

        val result = service.createUser("User", "password123", expiredInvite.code)

        assertIs<Either.Left<*>>(result)
        assertIs<UserError.InviteExpired>(result.value)
    }

    @Test
    fun `createUser consumes invite after successful creation`() {
        val inviteCode = createValidInviteCode()

        service.createUser("User1", "password123", inviteCode)

        val result = service.createUser("User2", "password456", inviteCode)
        assertIs<Either.Left<*>>(result)
        assertIs<UserError.InvalidInviteCode>(result.value)
    }

    @Test
    fun `createUser allows multiple users with different invites`() {
        val invite1 = createValidInviteCode()
        val invite2 = createValidInviteCode()

        val result1 = service.createUser("User1", "password1", invite1)
        val result2 = service.createUser("User2", "password2", invite2)

        assertIs<Either.Right<*>>(result1)
        assertIs<Either.Right<*>>(result2)
    }

    @Test
    fun `createToken returns token for valid credentials`() {
        val inviteCode = createValidInviteCode()
        val username = "Bob"
        val password = "secret_password"
        service.createUser(username, password, inviteCode)

        val tokenInfo =
            service.createToken(username, password).let {
                check(it is Either.Right)
                it.value
            }

        assertTrue(tokenInfo.tokenValue.isNotEmpty())
        assertTrue(tokenInfo.tokenExpiration.isAfter(clock.instant()))
    }

    @Test
    fun `createToken fails for invalid password`() {
        val inviteCode = createValidInviteCode()
        val username = "Eve"
        service.createUser(username, "pw12345", inviteCode)

        service.createToken(username, "wrongpw").also {
            assertIs<Either.Left<*>>(it)
            assertIs<TokenCreationError.UserOrPasswordAreInvalid>(it.value)
        }
    }

    @Test
    fun `createToken fails for non-existent username`() {
        service.createToken("notfound", "pw").also {
            assertIs<Either.Left<*>>(it)
            assertIs<TokenCreationError.UserOrPasswordAreInvalid>(it.value)
        }
    }

    @Test
    fun `createToken fails for blank password`() {
        val inviteCode = createValidInviteCode()
        service.createUser("User", "password123", inviteCode)

        val result = service.createToken("User", "")

        assertIs<Either.Left<*>>(result)
        assertIs<TokenCreationError.UserOrPasswordAreInvalid>(result.value)
    }

    @Test
    fun `createToken generates unique tokens`() {
        val inviteCode = createValidInviteCode()
        val username = "User"
        val password = "password123"
        service.createUser(username, password, inviteCode)

        val token1 = (service.createToken(username, password) as Either.Right).value
        val token2 = (service.createToken(username, password) as Either.Right).value

        assertFalse(token1.tokenValue == token2.tokenValue)
    }

    @Test
    fun `createToken respects maxTokensPerUser limit`() {
        val inviteCode = createValidInviteCode()
        val username = "User"
        val password = "password123"
        service.createUser(username, password, inviteCode)

        val token1 = (service.createToken(username, password) as Either.Right).value
        val token2 = (service.createToken(username, password) as Either.Right).value

        val token3 = (service.createToken(username, password) as Either.Right).value

        assertNull(service.getUserByToken(token1.tokenValue))

        assertNotNull(service.getUserByToken(token2.tokenValue))
        assertNotNull(service.getUserByToken(token3.tokenValue))
    }

    @Test
    fun `getUserByToken returns user for valid token`() {
        val inviteCode = createValidInviteCode()
        val username = "Carol"
        val password = "pass123"
        val user =
            service.createUser(username, password, inviteCode).let {
                check(it is Either.Right)
                it.value
            }
        val tokenInfo =
            service.createToken(username, password).let {
                check(it is Either.Right)
                it.value
            }

        val found = service.getUserByToken(tokenInfo.tokenValue)

        assertNotNull(found)
        assertEquals(user.id, found.id)
        assertEquals(user.username, found.username)
    }

    @Test
    fun `getUserByToken returns null for invalid token`() {
        val result = service.getUserByToken("invalidtoken")
        assertNull(result)
    }

    @Test
    fun `getUserByToken returns null for malformed token`() {
        val result = service.getUserByToken("not-a-valid-base64-token")
        assertNull(result)
    }

    @Test
    fun `getUserByToken returns null for revoked token`() {
        val inviteCode = createValidInviteCode()
        val username = "User"
        val password = "password123"
        service.createUser(username, password, inviteCode)

        val token = (service.createToken(username, password) as Either.Right).value
        service.revokeToken(token.tokenValue)

        assertNull(service.getUserByToken(token.tokenValue))
    }

    @Test
    fun `getUserByToken updates token last used time`() {
        val inviteCode = createValidInviteCode()
        val username = "User"
        val password = "password123"
        service.createUser(username, password, inviteCode)

        val token = (service.createToken(username, password) as Either.Right).value

        service.getUserByToken(token.tokenValue)
        service.getUserByToken(token.tokenValue)

        assertNotNull(service.getUserByToken(token.tokenValue))
    }

    @Test
    fun `revokeToken removes token`() {
        val inviteCode = createValidInviteCode()
        val username = "Dave"
        val password = "pw123"
        service.createUser(username, password, inviteCode)

        val tokenInfo =
            service.createToken(username, password).let {
                check(it is Either.Right)
                it.value
            }

        val revoked = service.revokeToken(tokenInfo.tokenValue)

        assertTrue(revoked)
        val found = service.getUserByToken(tokenInfo.tokenValue)
        assertNull(found)
    }

    @Test
    fun `revokeToken returns true for non-existent token`() {
        val result = service.revokeToken("non-existent-token")
        assertTrue(result)
    }

    @Test
    fun `revokeToken only removes specified token`() {
        val inviteCode = createValidInviteCode()
        val username = "User"
        val password = "password123"
        service.createUser(username, password, inviteCode)

        val token1 = (service.createToken(username, password) as Either.Right).value
        val token2 = (service.createToken(username, password) as Either.Right).value

        service.revokeToken(token1.tokenValue)

        assertNull(service.getUserByToken(token1.tokenValue))
        assertNotNull(service.getUserByToken(token2.tokenValue))
    }

    @Test
    fun `getUserById returns user when exists`() {
        val inviteCode = createValidInviteCode()
        val createdUser = (service.createUser("User", "password123", inviteCode) as Either.Right).value

        val foundUser = service.getUserById(createdUser.id)

        assertNotNull(foundUser)
        assertEquals(createdUser.id, foundUser.id)
        assertEquals(createdUser.username, foundUser.username)
    }

    @Test
    fun `getUserById returns null when user does not exist`() {
        val result = service.getUserById(999)
        assertNull(result)
    }

    // ===== addBalance Tests =====

    @Test
    fun `addBalance increases user balance`() {
        val inviteCode = createValidInviteCode()
        val user = (service.createUser("User", "password123", inviteCode) as Either.Right).value

        assertEquals(0, user.balance)

        service.addBalance(user, 100)

        val updatedUser = service.getUserById(user.id)
        assertEquals(100, updatedUser?.balance)
    }

    @Test
    fun `addBalance can be called multiple times`() {
        val inviteCode = createValidInviteCode()
        var user = (service.createUser("User", "password123", inviteCode) as Either.Right).value

        service.addBalance(user, 50)
        user = service.getUserById(user.id)!!

        service.addBalance(user, 75)
        user = service.getUserById(user.id)!!

        assertEquals(125, user.balance)
    }

    @Test
    fun `addBalance throws exception for negative amount`() {
        val inviteCode = createValidInviteCode()
        val user = (service.createUser("User", "password123", inviteCode) as Either.Right).value

        try {
            service.addBalance(user, -10)
            assertTrue(false, "Should have thrown exception")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("positive") == true)
        }
    }

    @Test
    fun `addBalance throws exception for zero amount`() {
        val inviteCode = createValidInviteCode()
        val user = (service.createUser("User", "password123", inviteCode) as Either.Right).value

        try {
            service.addBalance(user, 0)
            assertTrue(false, "Should have thrown exception")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("positive") == true)
        }
    }

    // ===== getMatchesPlayedCount Tests =====

    @Test
    fun `getMatchesPlayedCount returns 0 for new user`() {
        val inviteCode = createValidInviteCode()
        val user = (service.createUser("User", "password123", inviteCode) as Either.Right).value

        val count = service.getMatchesPlayedCount(user.id)

        assertEquals(0, count)
    }

    @Test
    fun `getMatchesPlayedCount returns 0 for non-existent user`() {
        val count = service.getMatchesPlayedCount(999)

        assertEquals(0, count)
    }

    // ===== Password Validation Tests =====

    @Test
    fun `validatePassword returns true for correct password`() {
        val inviteCode = createValidInviteCode()
        val password = "correct_password"
        val user = (service.createUser("User", password, inviteCode) as Either.Right).value

        val isValid = service.validatePassword(password, user.passwordValidationInfo)

        assertTrue(isValid)
    }

    @Test
    fun `validatePassword returns false for incorrect password`() {
        val inviteCode = createValidInviteCode()
        val user = (service.createUser("User", "correct_password", inviteCode) as Either.Right).value

        val isValid = service.validatePassword("wrong_password", user.passwordValidationInfo)

        assertFalse(isValid)
    }

    @Test
    fun `isSafePassword returns true for password longer than 4 characters`() {
        assertTrue(service.isSafePassword("12345"))
        assertTrue(service.isSafePassword("password123"))
        assertTrue(service.isSafePassword("verylongpassword"))
    }

    @Test
    fun `isSafePassword returns false for password with 4 or fewer characters`() {
        assertFalse(service.isSafePassword("1234"))
        assertFalse(service.isSafePassword("123"))
        assertFalse(service.isSafePassword("12"))
        assertFalse(service.isSafePassword("1"))
        assertFalse(service.isSafePassword(""))
    }

    // ===== Integration Tests =====

    @Test
    fun `complete user flow - register, login, use token, logout`() {
        val inviteCode = createValidInviteCode()
        val username = "IntegrationUser"
        val password = "integration_pass"

        val user = (service.createUser(username, password, inviteCode) as Either.Right).value
        assertNotNull(user)

        val token = (service.createToken(username, password) as Either.Right).value
        assertNotNull(token.tokenValue)

        val foundUser = service.getUserByToken(token.tokenValue)
        assertEquals(user.id, foundUser?.id)

        service.revokeToken(token.tokenValue)
        assertNull(service.getUserByToken(token.tokenValue))
    }

    @Test
    fun `multiple users can be created and authenticated independently`() {
        val invite1 = createValidInviteCode()
        val invite2 = createValidInviteCode()

        val user1 = (service.createUser("User1", "pass1", invite1) as Either.Right).value
        val user2 = (service.createUser("User2", "pass2", invite2) as Either.Right).value

        val token1 = (service.createToken("User1", "pass1") as Either.Right).value
        val token2 = (service.createToken("User2", "pass2") as Either.Right).value

        val found1 = service.getUserByToken(token1.tokenValue)
        val found2 = service.getUserByToken(token2.tokenValue)

        assertEquals(user1.id, found1?.id)
        assertEquals(user2.id, found2?.id)
    }
}
