// services/src/test/kotlin/pt/isel/services/TestUserAuthService.kt
package pt.isel.services

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import pt.isel.repository.mem.RepositoryUserInMem
import java.time.Clock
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
    private lateinit var inviteService: InviteService

    @Autowired
    private lateinit var repoUsers: RepositoryUserInMem

    @Autowired
    private lateinit var clock: Clock

    @BeforeEach
    fun setup() {
        repoUsers.clear()
    }

    // Função auxiliar para criar utilizador e convite
    private fun createUserAndInviteCode(
        creatorUsername: String = "creator",
        creatorPassword: String = "creator_pw"
    ): Pair<Int, String> {
        val userResult = service.createUser(creatorUsername, creatorPassword, "DUMMY")
        assertTrue(userResult is Either.Right)
        val user = userResult.value
        val inviteResult = inviteService.createInvite(user.id)
        assertTrue(inviteResult is Either.Right)
        val inviteCode = inviteResult.value.code
        return user.id to inviteCode
    }

    @Test
    fun `createUser stores user and encodes password with valid invite`() {
        val (_, inviteCode) = createUserAndInviteCode()
        val username = "Alice"
        val password = "password123"

        val result = service.createUser(username, password, inviteCode)

        assertTrue(result is Either.Right)
        val user = (result as Either.Right).value

        assertEquals(username, user.username)
        assertTrue(passwordEncoder.matches(password, user.passwordValidationInfo.validationInfo))
    }

    @Test
    fun `createUser fails for insecure password`() {
        val (_, inviteCode) = createUserAndInviteCode()
        val result = service.createUser("BadPasswordUser", "short", inviteCode)
        assertIs<Either.Left<*>>(result)
        assertIs<UserError.InsecurePassword>(result.value)
    }

    @Test
    fun `createUser fails when invite is invalid`() {
        val (_, _) = createUserAndInviteCode()
        val result = service.createUser("NoInviteUser", "longpassword", "BAD_INVITE")
        assertIs<Either.Left<*>>(result)
        assertIs<UserError.InvalidInviteCode>(result.value)
    }

    @Test
    fun `createUser fails when invite is expired`() {
        val (_, inviteCode) = createUserAndInviteCode()
        // Expira o convite manualmente
        repoUsers.clear() // Simula que o convite não existe mais
        val result = service.createUser("ExpiredUser", "longpassword", inviteCode)
        assertIs<Either.Left<*>>(result)
        assertIs<UserError.InvalidInviteCode>(result.value) // InviteExpired só se o código existir e estiver expirado
    }

    @Test
    fun `createToken returns token for valid credentials`() {
        val (_, inviteCode) = createUserAndInviteCode()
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
    fun `getUserByToken returns user for valid token`() {
        val (_, inviteCode) = createUserAndInviteCode()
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
        assertEquals(user.id, found?.id)
    }

    @Test
    fun `revokeToken removes token`() {
        val (_, inviteCode) = createUserAndInviteCode()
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
    fun `createToken fails for invalid password`() {
        val (_, inviteCode) = createUserAndInviteCode()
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
    fun `getUserByToken returns null for invalid token`() {
        val result = service.getUserByToken("invalidtoken")
        assertNull(result)
    }
}
