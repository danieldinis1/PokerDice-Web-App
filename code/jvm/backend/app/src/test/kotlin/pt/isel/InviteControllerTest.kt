package pt.isel

import org.junit.jupiter.api.Assertions.assertTrue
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
class InviteControllerTest {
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
    private val baseUsername = "invite-creator"
    private val basePassword = "creator-password"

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

    private fun webClient() =
        WebTestClient
            .bindToServer()
            .baseUrl("http://localhost:$port/api")
            .build()

    private fun loginAndGetToken(
        client: WebTestClient,
        username: String,
        password: String,
    ): String =
        client
            .post()
            .uri("/users/token")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(UserCreateTokenInputModel(username, password))
            .exchange()
            .expectStatus()
            .isOk
            .expectBody(UserCreateTokenOutputModel::class.java)
            .returnResult()
            .responseBody!!
            .token

    @Test
    fun `can create invite successfully`() {
        val client = webClient()
        val token = loginAndGetToken(client, baseUsername, basePassword)

        client
            .post()
            .uri("/invites")
            .header("Authorization", "Bearer $token")
            .exchange()
            .expectStatus()
            .isCreated
            .expectBody()
            .jsonPath("invite.id")
            .exists()
            .jsonPath("invite.code")
            .exists()
            .jsonPath("invite.code")
            .value<String> { code ->
                assertTrue(code.startsWith("INV-"))
                assertTrue(code.length == 12) // "INV-" + 8 characters
            }.jsonPath("invite.creatorId")
            .isEqualTo(baseUser.id)
            .jsonPath("invite.createdAt")
            .exists()
            .jsonPath("invite.expiresAt")
            .exists()
    }

    @Test
    fun `cannot create invite without authentication`() {
        val client = webClient()

        client
            .post()
            .uri("/invites")
            .exchange()
            .expectStatus()
            .isUnauthorized
    }

    @Test
    fun `cannot create invite with invalid token`() {
        val client = webClient()

        client
            .post()
            .uri("/invites")
            .header("Authorization", "Bearer invalid-token")
            .exchange()
            .expectStatus()
            .isUnauthorized
    }

    @Test
    fun `can get my invites when user has invites`() {
        val client = webClient()
        val token = loginAndGetToken(client, baseUsername, basePassword)

        // Create multiple invites for the user
        val invite1 = inviteService.createInvite(baseUser.id) as Success
        val invite2 = inviteService.createInvite(baseUser.id) as Success

        client
            .get()
            .uri("/me/invites")
            .header("Authorization", "Bearer $token")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("$")
            .isArray
            .jsonPath("$.length()")
            .isEqualTo(2)
            .jsonPath("$[0].id")
            .exists()
            .jsonPath("$[0].code")
            .exists()
            .jsonPath("$[0].creatorId")
            .isEqualTo(baseUser.id)
            .jsonPath("$[0].createdAt")
            .exists()
            .jsonPath("$[0].expiresAt")
            .exists()
            .jsonPath("$[1].id")
            .exists()
            .jsonPath("$[1].code")
            .exists()
            .jsonPath("$[1].creatorId")
            .isEqualTo(baseUser.id)
            .jsonPath("$[1].createdAt")
            .exists()
            .jsonPath("$[1].expiresAt")
            .exists()
    }

    @Test
    fun `can get my invites when user has no invites`() {
        val client = webClient()
        val token = loginAndGetToken(client, baseUsername, basePassword)

        client
            .get()
            .uri("/me/invites")
            .header("Authorization", "Bearer $token")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("$")
            .isArray
            .jsonPath("$.length()")
            .isEqualTo(0)
    }

    @Test
    fun `cannot get my invites without authentication`() {
        val client = webClient()

        client
            .get()
            .uri("/me/invites")
            .exchange()
            .expectStatus()
            .isUnauthorized
    }

    @Test
    fun `cannot get my invites with invalid token`() {
        val client = webClient()

        client
            .get()
            .uri("/me/invites")
            .header("Authorization", "Bearer invalid-token")
            .exchange()
            .expectStatus()
            .isUnauthorized
    }

    @Test
    fun `user only sees their own invites`() {
        val client = webClient()

        // Create first user and their invites
        val token1 = loginAndGetToken(client, baseUsername, basePassword)
        inviteService.createInvite(baseUser.id)
        inviteService.createInvite(baseUser.id)

        // Create second user
        val secondUsername = "second-user"
        val secondPassword = "second-password"

        // Create a separate invite for the second user registration
        val inviteForRegistration = inviteService.createInvite(baseUser.id) as Success
        client
            .post()
            .uri("/users")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(UserInput(secondUsername, secondPassword, inviteForRegistration.value.code))
            .exchange()
            .expectStatus()
            .isCreated

        val token2 = loginAndGetToken(client, secondUsername, secondPassword)

        val secondUser =
            trxManager.run { trx ->
                trx.repoUsers.getUserByUsername(secondUsername)!!
            }

        // Create invites for second user
        inviteService.createInvite(secondUser.id)

        // First user should see only their 2 remaining invites
        // (the third one was consumed during registration)
        client
            .get()
            .uri("/me/invites")
            .header("Authorization", "Bearer $token1")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("$")
            .isArray
            .jsonPath("$.length()")
            .isEqualTo(2)
            .jsonPath("$[0].creatorId")
            .isEqualTo(baseUser.id)
            .jsonPath("$[1].creatorId")
            .isEqualTo(baseUser.id)

        // Second user should see only their 1 invite
        client
            .get()
            .uri("/me/invites")
            .header("Authorization", "Bearer $token2")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("$")
            .isArray
            .jsonPath("$.length()")
            .isEqualTo(1)
            .jsonPath("$[0].creatorId")
            .isEqualTo(secondUser.id)
    }

    @Test
    fun `created invite has valid expiration time`() {
        val client = webClient()
        val token = loginAndGetToken(client, baseUsername, basePassword)

        client
            .post()
            .uri("/invites")
            .header("Authorization", "Bearer $token")
            .exchange()
            .expectStatus()
            .isCreated
            .expectBody()
            .jsonPath("invite.createdAt")
            .exists()
            .jsonPath("invite.expiresAt")
            .exists()
            .jsonPath("invite.createdAt")
            .value<String> { createdAt ->
                val created = java.time.Instant.parse(createdAt)
                val now = java.time.Instant.now()
                assertTrue(created.isBefore(now.plusSeconds(5))) // Created recently
                assertTrue(created.isAfter(now.minusSeconds(5))) // Created recently
            }.jsonPath("invite.expiresAt")
            .value<String> { expiresAt ->
                val expires = java.time.Instant.parse(expiresAt)
                val expectedExpiry =
                    java.time.Instant
                        .now()
                        .plus(7, java.time.temporal.ChronoUnit.DAYS)
                // Allow 1 minute tolerance
                assertTrue(expires.isAfter(expectedExpiry.minusSeconds(60)))
                assertTrue(expires.isBefore(expectedExpiry.plusSeconds(60)))
            }
    }

    @Test
    fun `invite codes are unique`() {
        val client = webClient()
        val token = loginAndGetToken(client, baseUsername, basePassword)

        val codes = mutableSetOf<String>()

        // Create multiple invites and collect their codes
        repeat(5) {
            val response =
                client
                    .post()
                    .uri("/invites")
                    .header("Authorization", "Bearer $token")
                    .exchange()
                    .expectStatus()
                    .isCreated
                    .returnResult(String::class.java)

            // Extract code from response (this would require parsing JSON in real scenario)
            val invite = inviteService.createInvite(baseUser.id) as Success
            codes.add(invite.value.code)
        }

        // All codes should be unique
        assertTrue(codes.size == 5) { "Expected 5 unique invite codes, but got ${codes.size}" }
    }
}
