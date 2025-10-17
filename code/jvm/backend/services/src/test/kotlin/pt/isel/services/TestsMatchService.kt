package pt.isel.services

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.User
import pt.isel.repository.mem.RepositoryLobbyInMem
import pt.isel.repository.mem.RepositoryMatchInMem
import pt.isel.repository.mem.RepositoryRoundInMem
import pt.isel.repository.mem.RepositoryUserInMem

@SpringJUnitConfig(TestConfig::class)
class MatchServiceTests {

    @Autowired
    private lateinit var matchService: MatchService
    @Autowired
    private lateinit var lobbyService: LobbyService

    @Autowired
    private lateinit var repoUsers: RepositoryUserInMem
    @Autowired
    private lateinit var repoLobbies: RepositoryLobbyInMem
    @Autowired
    private lateinit var repoMatches: RepositoryMatchInMem
    @Autowired
    private lateinit var repoRounds: RepositoryRoundInMem


    private val hostId = 1
    private val player2Id = 2
    private val player3Id = 3
    private val playerPoorId = 4

    private fun createTestUser(id: Int, username: String, balance: Int): User {
        val user = User(
            id = id,
            username = username,
            passwordValidationInfo = PasswordValidationInformation("hash"),
            balance = balance,
            totalBetsPlaced = 0
        )
        repoUsers.save(user)
        return user
    }

    @BeforeEach
    fun setup() {
        repoUsers.clear()
        repoLobbies.clear()
        repoMatches.clear()
        repoRounds.clear()

        createTestUser(hostId, "hostUser", 100)
        createTestUser(player2Id, "playerTwo", 100)
        createTestUser(player3Id, "playerThree", 100)
        createTestUser(playerPoorId, "poorUser", 0)
    }

    // --- Testes para createMatch ---

    @Test
    fun `createMatch should successfully create a match and first round`() {
        val maxPlayers = 3
        val rounds = 5
        val lobbyResult = lobbyService.createLobby(hostId, "Test Match Lobby", rounds, maxPlayers)
        assertTrue(lobbyResult is Either.Right)
        val lobby = (lobbyResult as Either.Right).value

        assertTrue(lobbyService.joinLobby(lobby.id, player2Id) is Either.Right)
        assertTrue(lobbyService.joinLobby(lobby.id, player3Id) is Either.Right)

        val result = matchService.createMatch(lobby.id, 1, lobby.numberRounds)

        assertTrue(result is Either.Right)
        val createdMatch = (result as Either.Right).value

        // 4. Verificar o Match no repositório
        val foundMatch = repoMatches.findById(createdMatch.id)
        assertNotNull(foundMatch)
        assertEquals(lobby.id, foundMatch?.lobbyId)
        assertEquals(maxPlayers, foundMatch?.players?.size)
        assertEquals(1, foundMatch?.currentRound)

        // 5. Verificar a criação da primeira Round
        val round = repoRounds.findByMatchIdAndRoundNumber(createdMatch.id, 1)
        assertNotNull(round)
        assertEquals(maxPlayers, round?.totalTurns)

        // 6. Verificar a dedução de saldo e incremento de apostas
        val host = repoUsers.findById(hostId)
        val player2 = repoUsers.findById(player2Id)
        val player3 = repoUsers.findById(player3Id)

        // Saldo inicial é 100, deduz 1
        assertEquals(99, host?.balance)
        assertEquals(1, host?.totalBetsPlaced)
        assertEquals(99, player2?.balance)
        assertEquals(99, player3?.balance)
    }

    @Test
    fun `createMatch should fail with InvalidNumberOfRounds if currentRound is zero`() {
        val result = matchService.createMatch(999, 0, 5)
        assertTrue(result is Either.Left)
        assertEquals(MatchError.InvalidNumberOfRounds, (result as Either.Left).value)
    }

    @Test
    fun `createMatch should fail with InvalidMaxRounds if maxRounds is zero`() {
        val result = matchService.createMatch(999, 1, 0)
        assertTrue(result is Either.Left)
        assertEquals(MatchError.InvalidMaxRounds, (result as Either.Left).value)
    }

    @Test
    fun `createMatch should fail with LobbyNotFound if lobby does not exist`() {
        val result = matchService.createMatch(999, 1, 5)
        assertTrue(result is Either.Left)
        assertEquals(MatchError.LobbyNotFound, (result as Either.Left).value)
    }

    @Test
    fun `createMatch should fail if the associated lobby has no players`() {
        val emptyLobbyResult = lobbyService.createLobby(hostId, "Empty Lobby", 3, 4)
        assertTrue(emptyLobbyResult is Either.Right)
        val emptyLobby = (emptyLobbyResult as Either.Right).value

        repoLobbies.leaveLobby(emptyLobby.id, hostId)

        val result = matchService.createMatch(emptyLobby.id, 1, emptyLobby.numberRounds)

        assertTrue(result is Either.Left)
        assertEquals(MatchError.LobbyNotFound, (result as Either.Left).value)
    }

    // --- Testes para getMatchById ---

    @Test
    fun `getMatchById should return null for non-existent match`() {
        assertNull(matchService.getMatchById(999))
    }

    @Test
    fun `getMatchById should return the match for an existent match`() {
        val lobbyResult = lobbyService.createLobby(hostId, "Lobby", 3, 2)
        assertTrue(lobbyResult is Either.Right)
        val lobby = (lobbyResult as Either.Right).value
        lobbyService.joinLobby(lobby.id, player2Id)

        val createdMatchResult = matchService.createMatch(lobby.id, 1, 3)
        assertTrue(createdMatchResult is Either.Right)
        val createdMatchId = (createdMatchResult as Either.Right).value.id

        assertNotNull(matchService.getMatchById(createdMatchId))
    }
}