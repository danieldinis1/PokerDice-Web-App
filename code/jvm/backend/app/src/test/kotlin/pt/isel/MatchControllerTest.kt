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
import pt.isel.domain.game.Match
import pt.isel.http.model.CreateMatchInputModel
import pt.isel.http.model.HoldInputModel
import pt.isel.http.model.UserCreateTokenInputModel
import pt.isel.http.model.UserCreateTokenOutputModel
import pt.isel.http.model.UserInput
import pt.isel.repository.TransactionManager
import pt.isel.repository.mem.RepositoryGameHandInMem
import pt.isel.services.HandsService
import pt.isel.services.InviteService
import pt.isel.services.LobbyService
import pt.isel.services.MatchService
import pt.isel.services.Success
import kotlin.test.assertTrue

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@SpringBootTest(
    classes = [TestConfig::class, TestWebConfig::class],
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
)
class MatchControllerTest {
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

    @Autowired
    private lateinit var matchService: MatchService

    @Autowired
    private lateinit var handsService: HandsService

    private lateinit var baseUser: User
    private val baseUsername = "match-host"
    private val basePassword = "match-password"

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

    private fun createUserWithBalance(
        username: String,
        password: String,
        balance: Int,
    ): User {
        val invite = inviteService.createInvite(baseUser.id) as Success
        val client = webClient()

        client
            .post()
            .uri("/users")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(UserInput(username, password, invite.value.code))
            .exchange()
            .expectStatus()
            .isCreated

        return trxManager.run { trx ->
            val user = trx.repoUsers.getUserByUsername(username)!!
            user.balance += balance
            trx.repoUsers.save(user)
            user
        }
    }

    private fun createLobbyWithPlayers(): Int {
        trxManager.run { trx ->
            baseUser.balance += 1000
            trx.repoUsers.save(baseUser)
        }

        val player2 = createUserWithBalance("lobby-player2", "password123", 1000)

        val lobbyResult =
            lobbyService.createLobby(
                hostId = baseUser.id,
                description = "Test lobby",
                numberRounds = 3,
                maxPlayers = 2,
            )
        require(lobbyResult is Success) { "Failed to create lobby" }

        val joinResult = lobbyService.joinLobby(lobbyResult.value.id, player2.id)
        require(joinResult is Success) { "Failed to join second player to lobby" }

        return lobbyResult.value.id
    }

    // ===== Create Match Tests =====

    @Test
    fun `can create match successfully`() {
        val client = webClient()
        val lobbyId = createLobbyWithPlayers()

        val matchInput =
            CreateMatchInputModel(
                lobbyId = lobbyId,
                maxRounds = 3,
            )

        client
            .post()
            .uri("/matches")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(matchInput)
            .exchange()
            .expectStatus()
            .isCreated
            .expectHeader()
            .value("Location") { location ->
                assertTrue(location.startsWith("/api/matches/"))
            }.expectBody()
            .jsonPath("id")
            .exists()
            .jsonPath("lobbyId")
            .isEqualTo(lobbyId)
            .jsonPath("currentRound")
            .isEqualTo(1)
            .jsonPath("maxRounds")
            .isEqualTo(3)
            .jsonPath("winnerId")
            .doesNotExist()
    }

    @Test
    fun `cannot create match with invalid lobby id`() {
        val client = webClient()

        val matchInput =
            CreateMatchInputModel(
                lobbyId = 99999,
                maxRounds = 3,
            )

        client
            .post()
            .uri("/matches")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(matchInput)
            .exchange()
            .expectStatus()
            .isNotFound
            .expectHeader()
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody()
            .jsonPath("title")
            .isEqualTo("lobby-not-found")
    }

    @Test
    fun `cannot create match with invalid number of rounds`() {
        val client = webClient()
        val lobbyId = createLobbyWithPlayers()

        val matchInput =
            CreateMatchInputModel(
                lobbyId = lobbyId,
                maxRounds = 0,
            )

        client
            .post()
            .uri("/matches")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(matchInput)
            .exchange()
            .expectStatus()
            .isBadRequest
            .expectHeader()
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody()
            .jsonPath("title")
            .isEqualTo("invalid-max-rounds")
    }

    // ===== Get Match Tests =====

    @Test
    fun `can get match by id successfully`() {
        val client = webClient()
        val lobbyId = createLobbyWithPlayers()

        // Create match via service
        val matchResult = matchService.createMatch(lobbyId, 1, 3)
        require(matchResult is Success<Match>) { "Failed to create match" }
        val match = matchResult.value

        client
            .get()
            .uri("/matches/${match.id}")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("id")
            .isEqualTo(match.id)
            .jsonPath("lobbyId")
            .isEqualTo(lobbyId)
            .jsonPath("currentRound")
            .isEqualTo(1)
            .jsonPath("maxRounds")
            .isEqualTo(3)
            .jsonPath("winnerId")
            .doesNotExist()
    }

    @Test
    fun `get match by invalid id returns bad request`() {
        val client = webClient()

        client
            .get()
            .uri("/matches/invalid-id")
            .exchange()
            .expectStatus()
            .isBadRequest
            .expectHeader()
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody()
            .jsonPath("title")
            .isEqualTo("match-not-found")
    }

    @Test
    fun `get match by non-existent id returns not found`() {
        val client = webClient()

        client
            .get()
            .uri("/matches/99999")
            .exchange()
            .expectStatus()
            .isNotFound
            .expectHeader()
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody()
            .jsonPath("title")
            .isEqualTo("match-not-found")
    }

    // ===== Roll Dice Tests =====

    @Test
    fun `can roll dice successfully`() {
        val client = webClient()
        val lobbyId = createLobbyWithPlayers() // Creates "match-host" and "lobby-player2"

        val matchResult = matchService.createMatch(lobbyId, 1, 3)
        require(matchResult is Success<Match>) { "Failed to create match" }
        val match = matchResult.value

        val turnResult =
            client
                .get()
                .uri("/matches/${match.id}/rounds/1/turn")
                .exchange()
                .expectStatus()
                .isOk
                .expectBody(Map::class.java)
                .returnResult()
                .responseBody!!

        val currentPlayerName = turnResult["currentPlayer"].toString()

        val (token, currentPlayerId) =
            if (currentPlayerName == baseUsername) {
                loginAndGetToken(client, baseUsername, basePassword) to baseUser.id
            } else {
                val p2 = trxManager.run { it.repoUsers.getUserByUsername("lobby-player2")!! }
                loginAndGetToken(client, "lobby-player2", "password123") to p2.id
            }

        val holdInput = HoldInputModel(listOf(0, 1))

        client
            .post()
            .uri("/matches/${match.id}/rounds/1/roll")
            .header("Authorization", "Bearer $token")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(holdInput)
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("id")
            .exists()
            .jsonPath("matchId")
            .isEqualTo(match.id)
            .jsonPath("roundNumber")
            .isEqualTo(1)
            .jsonPath("playerId")
            .isEqualTo(currentPlayerId) // Verifies the correct ID
            .jsonPath("handType")
            .exists()
            .jsonPath("rollsRemaining")
            .exists()
    }

    @Test
    fun `cannot roll dice without authentication`() {
        val client = webClient()
        val holdInput = HoldInputModel(listOf(0, 1))

        client
            .post()
            .uri("/matches/1/rounds/1/roll")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(holdInput)
            .exchange()
            .expectStatus()
            .isUnauthorized
    }

    @Test
    fun `cannot roll dice with invalid match id`() {
        val client = webClient()
        val token = loginAndGetToken(client, baseUsername, basePassword)
        val holdInput = HoldInputModel(listOf(0, 1))

        client
            .post()
            .uri("/matches/invalid/rounds/1/roll")
            .header("Authorization", "Bearer $token")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(holdInput)
            .exchange()
            .expectStatus()
            .isBadRequest
            .expectHeader()
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody()
            .jsonPath("title")
            .isEqualTo("invalid-match-or-round-number")
    }

    @Test
    fun `cannot roll dice for non-existent match`() {
        val client = webClient()
        val token = loginAndGetToken(client, baseUsername, basePassword)
        val holdInput = HoldInputModel(listOf(0, 1))

        client
            .post()
            .uri("/matches/99999/rounds/1/roll")
            .header("Authorization", "Bearer $token")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(holdInput)
            .exchange()
            .expectStatus()
            .isNotFound
            .expectHeader()
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody()
            .jsonPath("title")
            .isEqualTo("match-not-found")
    }

    // ===== Get Hands Tests =====

    @Test
    fun `can get hands in round successfully`() {
        val client = webClient()
        val lobbyId = createLobbyWithPlayers()

        // Create match via service
        val matchResult = matchService.createMatch(lobbyId, 1, 3)
        require(matchResult is Success<Match>) { "Failed to create match" }
        val match = matchResult.value

        client
            .get()
            .uri("/matches/${match.id}/rounds/1/hands")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("$")
            .isArray
    }

    @Test
    fun `get hands with invalid match id returns bad request`() {
        val client = webClient()

        client
            .get()
            .uri("/matches/invalid/rounds/1/hands")
            .exchange()
            .expectStatus()
            .isBadRequest
            .expectHeader()
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody()
            .jsonPath("title")
            .isEqualTo("invalid-match-or-round-number")
    }

    @Test
    fun `get hands for non-existent match returns not found`() {
        val client = webClient()

        client
            .get()
            .uri("/matches/99999/rounds/1/hands")
            .exchange()
            .expectStatus()
            .isNotFound
            .expectHeader()
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody()
            .jsonPath("title")
            .isEqualTo("match-not-found")
    }

    // ===== Skip Turn Tests =====

    @Test
    fun `can skip turn successfully`() {
        val client = webClient()
        val lobbyId = createLobbyWithPlayers()

        // Create match
        val matchInput = CreateMatchInputModel(lobbyId = lobbyId, maxRounds = 3)
        val matchResponse =
            client
                .post()
                .uri("/matches")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(matchInput)
                .exchange()
                .expectStatus()
                .isCreated
                .returnResult(String::class.java)

        val location = matchResponse.responseHeaders.location?.path ?: ""
        val matchId = location.substringAfterLast("/").toIntOrNull()
        require(matchId != null) { "Could not extract match ID" }

        val turnResult =
            client
                .get()
                .uri("/matches/$matchId/rounds/1/turn")
                .exchange()
                .expectStatus()
                .isOk
                .expectBody(Map::class.java)
                .returnResult()
                .responseBody!!

        val currentPlayerName = turnResult["currentPlayer"].toString()

        val token =
            if (currentPlayerName == baseUsername) {
                loginAndGetToken(client, baseUsername, basePassword)
            } else {
                loginAndGetToken(client, "lobby-player2", "password123")
            }

        client
            .post()
            .uri("/matches/$matchId/rounds/1/skip")
            .header("Authorization", "Bearer $token")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("message")
            .exists()
    }

    @Test
    fun `cannot skip turn without authentication`() {
        val client = webClient()

        client
            .post()
            .uri("/matches/1/rounds/1/skip")
            .exchange()
            .expectStatus()
            .isUnauthorized
    }

    @Test
    fun `cannot skip turn with invalid match id`() {
        val client = webClient()
        val token = loginAndGetToken(client, baseUsername, basePassword)

        client
            .post()
            .uri("/matches/invalid/rounds/1/skip")
            .header("Authorization", "Bearer $token")
            .exchange()
            .expectStatus()
            .isBadRequest
            .expectHeader()
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody()
            .jsonPath("title")
            .isEqualTo("invalid-match-or-round-number")
    }

    @Test
    fun `cannot skip turn for non-existent match`() {
        val client = webClient()
        val token = loginAndGetToken(client, baseUsername, basePassword)

        client
            .post()
            .uri("/matches/99999/rounds/1/skip")
            .header("Authorization", "Bearer $token")
            .exchange()
            .expectStatus()
            .isNotFound
            .expectHeader()
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody()
            .jsonPath("title")
            .isEqualTo("match-not-found")
    }

    // ===== Get Turn Tests =====

    @Test
    fun `can get current turn successfully`() {
        val client = webClient()
        val lobbyId = createLobbyWithPlayers()

        // Create match via service
        val matchResult = matchService.createMatch(lobbyId, 1, 3)
        require(matchResult is Success<Match>) { "Failed to create match" }
        val match = matchResult.value

        client
            .get()
            .uri("/matches/${match.id}/rounds/1/turn")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("currentPlayer")
            .exists()
            .jsonPath("nextPlayer")
            .exists()
            .jsonPath("allPlayers")
            .isArray
            .jsonPath("isFinished")
            .isBoolean
    }

    @Test
    fun `get turn with invalid match id returns bad request`() {
        val client = webClient()

        client
            .get()
            .uri("/matches/invalid/rounds/1/turn")
            .exchange()
            .expectStatus()
            .isBadRequest
            .expectHeader()
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody()
            .jsonPath("title")
            .isEqualTo("invalid-match-or-round-number")
    }

    @Test
    fun `get turn for non-existent match returns not found`() {
        val client = webClient()

        client
            .get()
            .uri("/matches/99999/rounds/1/turn")
            .exchange()
            .expectStatus()
            .isNotFound
            .expectHeader()
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody()
            .jsonPath("title")
            .isEqualTo("match-not-found")
    }

    @Test
    fun `get turn for non-existent round returns not found`() {
        val client = webClient()
        val lobbyId = createLobbyWithPlayers()

        // Create match via service
        val matchResult = matchService.createMatch(lobbyId, 1, 3)
        require(matchResult is Success<Match>) { "Failed to create match" }
        val match = matchResult.value

        client
            .get()
            .uri("/matches/${match.id}/rounds/999/turn")
            .exchange()
            .expectStatus()
            .isNotFound
            .expectHeader()
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody()
            .jsonPath("title")
            .isEqualTo("round-not-found")
    }

    // ===== Integration Tests =====

    @Test
    fun `complete match flow - create, roll dice, skip turn, get info`() {
        val client = webClient()
        val lobbyId = createLobbyWithPlayers()

        // Create match
        val matchInput = CreateMatchInputModel(lobbyId = lobbyId, maxRounds = 2)
        val matchResponse =
            client
                .post()
                .uri("/matches")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(matchInput)
                .exchange()
                .expectStatus()
                .isCreated
                .returnResult(String::class.java)

        val location = matchResponse.responseHeaders.location?.path ?: ""
        val matchId = location.substringAfterLast("/").toIntOrNull()
        require(matchId != null) { "Could not extract match ID" }

        // Get match info
        client
            .get()
            .uri("/matches/$matchId")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("id")
            .isEqualTo(matchId)

        // Get turn info
        val turnResult =
            client
                .get()
                .uri("/matches/$matchId/rounds/1/turn")
                .exchange()
                .expectStatus()
                .isOk
                .expectBody(Map::class.java)
                .returnResult()
                .responseBody!!

        val currentPlayerName = turnResult["currentPlayer"].toString()

        val token =
            if (currentPlayerName == baseUsername) {
                loginAndGetToken(client, baseUsername, basePassword)
            } else {
                loginAndGetToken(client, "lobby-player2", "password123")
            }

        // Roll dice
        val holdInput = HoldInputModel(listOf(0, 1))
        client
            .post()
            .uri("/matches/$matchId/rounds/1/roll")
            .header("Authorization", "Bearer $token")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(holdInput)
            .exchange()
            .expectStatus()
            .isOk

        // Get hands
        client
            .get()
            .uri("/matches/$matchId/rounds/1/hands")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("$")
            .isArray
    }

    @Test
    fun `error responses contain correct problem types`() {
        val client = webClient()
        val token = loginAndGetToken(client, baseUsername, basePassword)

        // Test various error scenarios
        listOf(
            Triple("/matches/invalid", "GET", "match-not-found"),
            Triple("/matches/99999", "GET", "match-not-found"),
            Triple("/matches/invalid/rounds/1/hands", "GET", "invalid-match-or-round-number"),
            Triple("/matches/99999/rounds/1/hands", "GET", "match-not-found"),
            Triple("/matches/invalid/rounds/1/turn", "GET", "invalid-match-or-round-number"),
            Triple("/matches/99999/rounds/1/turn", "GET", "match-not-found"),
        ).forEach { (uri, method, expectedTitle) ->
            val request =
                when (method) {
                    "GET" -> client.get().uri(uri)
                    else -> client.get().uri(uri)
                }

            request
                .exchange()
                .expectStatus()
                .is4xxClientError
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("title")
                .isEqualTo(expectedTitle)
        }
    }
}
