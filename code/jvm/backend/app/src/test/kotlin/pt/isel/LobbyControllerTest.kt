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
import pt.isel.domain.Lobby
import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.User
import pt.isel.http.model.CreateLobbyInputModel
import pt.isel.http.model.UserCreateTokenInputModel
import pt.isel.http.model.UserCreateTokenOutputModel
import pt.isel.http.model.UserInput
import pt.isel.repository.Transaction
import pt.isel.repository.TransactionManager
import pt.isel.repository.mem.RepositoryGameHandInMem
import pt.isel.services.Failure
import pt.isel.services.InviteService
import pt.isel.services.LobbyService
import pt.isel.services.Success
import kotlin.test.assertTrue

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@SpringBootTest(
    classes = [TestConfig::class, TestWebConfig::class],
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
)
class LobbyControllerTest {
    @LocalServerPort
    private var port: Int = 0

    @Autowired
    @Qualifier("transactionManager")
    private lateinit var trxManager: TransactionManager

    @Autowired
    private lateinit var inviteService: InviteService

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    @Autowired
    private lateinit var lobbyService: LobbyService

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
    fun `can create and retrieve a lobby`() {
        val client = webClient()

        val invite = inviteService.createInvite(baseUser.id) as Success
        val username = "lobby-host"
        val password = "strong-pass"
        client
            .post()
            .uri("/users")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(UserInput(username, password, invite.value.code))
            .exchange()
            .expectStatus()
            .isCreated

        val token = loginAndGetToken(client, username, password)

        trxManager.run<Unit> { trx: Transaction ->
            val userRepo = trx.repoUsers

            try {
                val user =
                    userRepo.getUserByUsername(username)
                        ?: throw IllegalStateException("User $username not found")

                user.balance += 1000

                userRepo.save(user)
            } catch (ex: Exception) {
                trx.rollback()
                throw ex
            }
        }

        val lobbyInput =
            CreateLobbyInputModel(
                description = "Friendly game",
                numberRounds = 3,
                maxPlayers = 4,
            )

        client
            .post()
            .uri("/lobbies")
            .header("Authorization", "Bearer $token")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(lobbyInput)
            .exchange()
            .expectStatus()
            .isCreated
            .expectHeader()
            .value("Location") {
                assertTrue(it.startsWith("/api/lobbies/"))
            }.expectBody()
            .jsonPath("description")
            .isEqualTo("Friendly game")
            .jsonPath("maxPlayers")
            .isEqualTo(4)
            .jsonPath("numberRounds")
            .isEqualTo(3)

        // Retrieve all lobbies
        client
            .get()
            .uri("/lobbies")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("$[0].description")
            .isEqualTo("Friendly game")
    }

    @Test
    fun `cannot create lobby with invalid number of rounds`() {
        val client = webClient()
        val invite = inviteService.createInvite(baseUser.id) as Success
        val username = "bad-rounds"
        val password = "good-pass"
        client
            .post()
            .uri("/users")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(UserInput(username, password, invite.value.code))
            .exchange()
            .expectStatus()
            .isCreated
        val token = loginAndGetToken(client, username, password)

        val invalidInput =
            CreateLobbyInputModel(
                description = "Invalid test",
                numberRounds = 0,
                maxPlayers = 4,
            )

        client
            .post()
            .uri("/lobbies")
            .header("Authorization", "Bearer $token")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(invalidInput)
            .exchange()
            .expectStatus()
            .isBadRequest
            .expectHeader()
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody()
            .jsonPath("title")
            .isEqualTo("invalid-number-of-rounds")
    }

    @Test
    fun `get lobby by invalid id returns bad request`() {
        val client = webClient()
        client
            .get()
            .uri("/lobbies/invalid-id")
            .exchange()
            .expectStatus()
            .isBadRequest
            .expectHeader()
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody()
            .jsonPath("title")
            .isEqualTo("lobby-not-found")
    }

    @Test
    fun `get lobby by not found id returns not found`() {
        val client = webClient()
        client
            .get()
            .uri("/lobbies/9999")
            .exchange()
            .expectStatus()
            .isNotFound
            .expectBody()
            .jsonPath("title")
            .isEqualTo("lobby-not-found")
    }

    @Test
    fun `join and leave lobby successfully`() {
        val client = webClient()

        // Add balance to baseUser before creating lobby
        trxManager.run<Unit> { trx ->
            val user =
                trx.repoUsers.findById(baseUser.id)
                    ?: throw IllegalStateException("Base user not found")
            user.balance += 1000
            trx.repoUsers.save(user)
        }

        val inviteResult = inviteService.createInvite(baseUser.id)

        require(
            inviteResult is Success,
        ) { "Failed to create invite: ${if (inviteResult is Failure) inviteResult.value else "Unknown error"}" }
        val invite = inviteResult.value
        require(invite.code.isNotEmpty()) { "Generated invite code is empty" }

        val username = "player-joiner"
        val password = "joiner-pass"

        // Register player
        client
            .post()
            .uri("/users")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(UserInput(username, password, invite.code))
            .exchange()
            .expectStatus()
            .isCreated

        val token = loginAndGetToken(client, username, password)

        // Assert token is valid
        require(token.isNotBlank()) { "Generated token is blank" }

        trxManager.run<Unit> { trx ->
            val user =
                trx.repoUsers.getUserByUsername(username)
                    ?: throw IllegalStateException("User $username not found")
            user.balance += 1000
            trx.repoUsers.save(user)
        }

        // Create lobby via service
        val lobbyResult =
            lobbyService.createLobby(
                hostId = baseUser.id,
                description = "Join test",
                numberRounds = 3,
                maxPlayers = 2,
            )

        require(lobbyResult is Success<Lobby>) {
            "Expected lobby creation to succeed but got Failure: ${(lobbyResult as Failure).value}"
        }
        val lobby = lobbyResult.value

        require(lobby.numberOfPlayers == 1) { "Expected lobby to have host as initial player, but it has ${lobby.numberOfPlayers} players" }
        require(lobby.hostId == baseUser.id) { "Expected host ID to match baseUser, but got ${lobby.hostId}" }
        require(lobby.maxPlayers == 2) { "Expected max players to be 2, but got ${lobby.maxPlayers}" }

        // Join lobby
        client
            .post()
            .uri("/lobbies/${lobby.id}/join")
            .header("Authorization", "Bearer $token")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("message")
            .isEqualTo("Successfully joined lobby")

        // Verify player count after joining (host + joiner = 2 players)
        val lobbyAfterJoin = lobbyService.getLobbyById(lobby.id)
        require(lobbyAfterJoin != null) { "Lobby not found after joining" }
        require(lobbyAfterJoin.numberOfPlayers == 2) {
            "Expected 2 players in lobby after joining (host + joiner), but found ${lobbyAfterJoin.numberOfPlayers}"
        }

        // Leave lobby
        client
            .post()
            .uri("/lobbies/${lobby.id}/leave")
            .header("Authorization", "Bearer $token")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("message")
            .isEqualTo("Successfully left lobby")

        val lobbyAfterLeave = lobbyService.getLobbyById(lobby.id)
        require(lobbyAfterLeave != null) { "Lobby not found after leaving" }
        require(lobbyAfterLeave.numberOfPlayers == 1) {
            "Expected 1 player in lobby after leaving (only host), but found ${lobbyAfterLeave.numberOfPlayers}"
        }
    }
}
