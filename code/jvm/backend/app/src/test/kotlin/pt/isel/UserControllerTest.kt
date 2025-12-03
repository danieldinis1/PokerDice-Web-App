package pt.isel

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.http.MediaType
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.web.reactive.server.WebTestClient
import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.User
import pt.isel.http.RequestTokenProcessor
import pt.isel.http.model.UserCreateTokenInputModel
import pt.isel.http.model.UserCreateTokenOutputModel
import pt.isel.http.model.UserInput
import pt.isel.repository.TransactionManager
import pt.isel.repository.mem.RepositoryGameHandInMem
import pt.isel.services.InviteService
import pt.isel.services.Success
import kotlin.test.assertTrue

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@SpringBootTest(
    classes = [TestConfig::class, TestWebConfig::class],
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
)
class UserControllerTest {
    @LocalServerPort
    private var port: Int = 0

    @Autowired
    @Qualifier("transactionManager")
    private lateinit var trxManager: TransactionManager

    @Autowired
    private lateinit var inviteService: InviteService

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    private lateinit var baseUser: User

    private val baseUsername = "host-user"
    private val basePassword = "host-password"

    @BeforeEach
    fun setup() {
        clearRepositories()
        baseUser = createBaseUser()
    }

    private fun clearRepositories() {
        trxManager.run { trx ->
            trx.repoUsers.clear()
            trx.repoInvites.clear()
            trx.repoLobbies.clear()
            trx.repoMatches.clear()
            trx.repoRounds.clear()
            (trx.repoGameHands as? RepositoryGameHandInMem)?.clear()
        }
    }

    private fun createBaseUser(): User {
        val passwordInfo = PasswordValidationInformation(passwordEncoder.encode(basePassword))
        return trxManager.run { trx ->
            trx.repoUsers.createUser(baseUsername, passwordInfo)
        }
    }

    @Test
    fun `can register login access home and logout`() {
        val inviteCode = createInviteCode()
        val username = "new-player"
        val password = "strong-password"
        val client = webClient()

        registerUser(client, username, password, inviteCode)
        val token = loginAndGetToken(client, username, password)

        accessHomeSuccessfully(client, token, username)
        accessHomeWithInvalidTokenFails(client, token)
        logoutSuccessfully(client, token)
        accessHomeAfterLogoutFails(client, token)
    }

    @Test
    fun `cannot register with invalid invite code`() {
        val client = webClient()
        registerUserWithInvalidInvite(client)
    }

    @Test
    fun `cannot register with insecure password`() {
        val inviteCode = createInviteCode()
        val client = webClient()
        registerUserWithWeakPassword(client, inviteCode)
    }

    private fun createInviteCode(): String {
        val result = inviteService.createInvite(baseUser.id)
        check(result is Success)
        return result.value.code
    }

    private fun webClient() =
        WebTestClient
            .bindToServer()
            .baseUrl("http://localhost:$port/api")
            .build()

    private fun registerUser(
        client: WebTestClient,
        username: String,
        password: String,
        inviteCode: String,
    ) {
        client
            .post()
            .uri("/users")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(UserInput(name = username, password = password, inviteCode = inviteCode))
            .exchange()
            .expectStatus()
            .isCreated
            .expectHeader()
            .value("Location") { headerValue ->
                assertTrue(headerValue.startsWith("/api/users/"))
            }
    }

    private fun loginAndGetToken(
        client: WebTestClient,
        username: String,
        password: String,
    ): String =
        client
            .post()
            .uri("/users/token")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(UserCreateTokenInputModel(username = username, password = password))
            .exchange()
            .expectStatus()
            .isOk
            .expectBody(UserCreateTokenOutputModel::class.java)
            .returnResult()
            .responseBody!!
            .token

    private fun accessHomeSuccessfully(
        client: WebTestClient,
        token: String,
        username: String,
    ) {
        client
            .get()
            .uri("/me")
            .header("Authorization", "Bearer $token")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("id")
            .isNumber
            .jsonPath("username")
            .isEqualTo(username)
            .jsonPath("balance")
            .isNumber
            .jsonPath("totalBetsPlaced")
            .isEqualTo(0)
            .jsonPath("matchesPlayed")
            .isEqualTo(0)
    }

    private fun accessHomeWithInvalidTokenFails(
        client: WebTestClient,
        token: String,
    ) {
        client
            .get()
            .uri("/me")
            .header("Authorization", "Bearer ${token}invalid")
            .exchange()
            .expectStatus()
            .isUnauthorized
            .expectHeader()
            .valueEquals("WWW-Authenticate", RequestTokenProcessor.SCHEME)
    }

    private fun logoutSuccessfully(
        client: WebTestClient,
        token: String,
    ) {
        client
            .post()
            .uri("/logout")
            .header("Authorization", "Bearer $token")
            .exchange()
            .expectStatus()
            .isOk
    }

    private fun accessHomeAfterLogoutFails(
        client: WebTestClient,
        token: String,
    ) {
        client
            .get()
            .uri("/me")
            .header("Authorization", "Bearer $token")
            .exchange()
            .expectStatus()
            .isUnauthorized
            .expectHeader()
            .valueEquals("WWW-Authenticate", RequestTokenProcessor.SCHEME)
    }

    private fun registerUserWithInvalidInvite(client: WebTestClient) {
        client
            .post()
            .uri("/users")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(UserInput(name = "player", password = "valid-pass", inviteCode = "INV-INVALID"))
            .exchange()
            .expectStatus()
            .isBadRequest
            .expectHeader()
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody()
            .jsonPath("title")
            .isEqualTo("invalid-invite-code")
    }

    private fun registerUserWithWeakPassword(
        client: WebTestClient,
        inviteCode: String,
    ) {
        client
            .post()
            .uri("/users")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(UserInput(name = "short-pass", password = "1234", inviteCode = inviteCode))
            .exchange()
            .expectStatus()
            .isBadRequest
            .expectHeader()
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody()
            .jsonPath("title")
            .isEqualTo("insecure-password")
    }
}
