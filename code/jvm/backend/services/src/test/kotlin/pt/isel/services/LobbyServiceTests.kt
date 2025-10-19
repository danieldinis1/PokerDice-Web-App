package pt.isel.services

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.User
import pt.isel.repository.mem.RepositoryInviteInMem
import pt.isel.repository.mem.RepositoryLobbyInMem
import pt.isel.repository.mem.RepositoryMatchInMem
import pt.isel.repository.mem.RepositoryRoundInMem
import pt.isel.repository.mem.RepositoryUserInMem

@SpringJUnitConfig(TestConfig::class)
class LobbyServiceTests {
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

    @Autowired
    private lateinit var repoInvites: RepositoryInviteInMem

    private val hostId = 1
    private val player2Id = 2
    private val player3Id = 3
    private val player4Id = 4
    private val playerPoorId = 5

    private fun createTestUser(
        id: Int,
        username: String,
        balance: Int,
    ): User {
        val user =
            User(
                id = id,
                username = username,
                passwordValidationInfo = PasswordValidationInformation("hash"),
                balance = balance,
                totalBetsPlaced = 0,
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
        repoInvites.clear()

        createTestUser(hostId, "hostUser", 100)
        createTestUser(player2Id, "playerTwo", 100)
        createTestUser(player3Id, "playerThree", 100)
        createTestUser(player4Id, "playerFour", 100)
        createTestUser(playerPoorId, "poorUser", 0)
    }

    @Test
    fun `createLobby should successfully create a lobby with valid parameters`() {
        val result = lobbyService.createLobby(hostId, "Test Lobby", 5, 3)

        assertTrue(result is Either.Right)
        val lobby = (result as Either.Right).value

        assertNotNull(lobby)
        assertEquals("Test Lobby", lobby.description)
        assertEquals(5, lobby.numberRounds)
        assertEquals(3, lobby.maxPlayers)
        assertEquals(1, lobby.numberOfPlayers)
        assertFalse(lobby.isStarted)
    }

    @Test
    fun `createLobby should fail with InvalidNumberOfRounds when rounds is zero`() {
        val result = lobbyService.createLobby(hostId, "Invalid Lobby", 0, 3)

        assertTrue(result is Either.Left)
        assertEquals(LobbyError.InvalidNumberOfRounds, (result as Either.Left).value)
    }

    @Test
    fun `createLobby should fail with InvalidNumberOfRounds when rounds is negative`() {
        val result = lobbyService.createLobby(hostId, "Invalid Lobby", -5, 3)

        assertTrue(result is Either.Left)
        assertEquals(LobbyError.InvalidNumberOfRounds, (result as Either.Left).value)
    }

    @Test
    fun `createLobby should fail with InvalidMaxPlayers when maxPlayers is less than 2`() {
        val result = lobbyService.createLobby(hostId, "Invalid Lobby", 5, 1)

        assertTrue(result is Either.Left)
        assertEquals(LobbyError.InvalidMaxPlayers, (result as Either.Left).value)
    }

    @Test
    fun `createLobby should fail with InvalidMaxPlayers when maxPlayers is greater than 6`() {
        val result = lobbyService.createLobby(hostId, "Invalid Lobby", 5, 7)

        assertTrue(result is Either.Left)
        assertEquals(LobbyError.InvalidMaxPlayers, (result as Either.Left).value)
    }

    @Test
    fun `createLobby should fail with InsufficientBalance when host has zero balance`() {
        val result = lobbyService.createLobby(playerPoorId, "Poor Host Lobby", 5, 3)

        assertTrue(result is Either.Left)
        assertEquals(LobbyError.InsufficientBalance, (result as Either.Left).value)
    }

    @Test
    fun `createLobby should fail with InsufficientBalance when host does not exist`() {
        val result = lobbyService.createLobby(999, "Non-existent Host", 5, 3)

        assertTrue(result is Either.Left)
        assertEquals(LobbyError.InsufficientBalance, (result as Either.Left).value)
    }

    @Test
    fun `getLobbyById should return lobby when it exists`() {
        val createResult = lobbyService.createLobby(hostId, "Test Lobby", 5, 3)
        assertTrue(createResult is Either.Right)
        val createdLobby = (createResult as Either.Right).value

        val foundLobby = lobbyService.getLobbyById(createdLobby.id)

        assertNotNull(foundLobby)
        assertEquals(createdLobby.id, foundLobby?.id)
        assertEquals("Test Lobby", foundLobby?.description)
    }

    @Test
    fun `getLobbyById should return null when lobby does not exist`() {
        val foundLobby = lobbyService.getLobbyById(999)

        assertNull(foundLobby)
    }

    @Test
    fun `getAllLobbies should return empty list when no lobbies exist`() {
        val lobbies = lobbyService.getAllLobbies()

        assertTrue(lobbies.isEmpty())
    }

    @Test
    fun `getAllLobbies should return all created lobbies`() {
        lobbyService.createLobby(hostId, "Lobby 1", 3, 2)
        lobbyService.createLobby(player2Id, "Lobby 2", 5, 4)

        val lobbies = lobbyService.getAllLobbies()

        assertEquals(2, lobbies.size)
    }

    @Test
    fun `joinLobby should successfully add player to lobby`() {
        val createResult = lobbyService.createLobby(hostId, "Test Lobby", 5, 3)
        assertTrue(createResult is Either.Right)
        val lobby = (createResult as Either.Right).value

        val joinResult = lobbyService.joinLobby(lobby.id, player2Id)

        assertTrue(joinResult is Either.Right)
        val updatedLobby = lobbyService.getLobbyById(lobby.id)
        assertEquals(2, updatedLobby?.numberOfPlayers)
    }

    @Test
    fun `joinLobby should fail with LobbyNotFound when lobby does not exist`() {
        val result = lobbyService.joinLobby(999, player2Id)

        assertTrue(result is Either.Left)
        assertEquals(LobbyError.LobbyNotFound, (result as Either.Left).value)
    }

    @Test
    fun `joinLobby should fail with InsufficientBalance when player has zero balance`() {
        val createResult = lobbyService.createLobby(hostId, "Test Lobby", 5, 3)
        assertTrue(createResult is Either.Right)
        val lobby = (createResult as Either.Right).value

        val result = lobbyService.joinLobby(lobby.id, playerPoorId)

        assertTrue(result is Either.Left)
        assertEquals(LobbyError.InsufficientBalance, (result as Either.Left).value)
    }

    @Test
    fun `joinLobby should fail with InsufficientBalance when player does not exist`() {
        val createResult = lobbyService.createLobby(hostId, "Test Lobby", 5, 3)
        assertTrue(createResult is Either.Right)
        val lobby = (createResult as Either.Right).value

        val result = lobbyService.joinLobby(lobby.id, 999)

        assertTrue(result is Either.Left)
        assertEquals(LobbyError.InsufficientBalance, (result as Either.Left).value)
    }

    @Test
    fun `joinLobby should fail with PlayerAlreadyInLobby when player joins twice`() {
        val createResult = lobbyService.createLobby(hostId, "Test Lobby", 5, 3)
        assertTrue(createResult is Either.Right)
        val lobby = (createResult as Either.Right).value

        lobbyService.joinLobby(lobby.id, player2Id)
        val result = lobbyService.joinLobby(lobby.id, player2Id)

        assertTrue(result is Either.Left)
        assertEquals(LobbyError.PlayerAlreadyInLobby, (result as Either.Left).value)
    }

    @Test
    fun `joinLobby should fail with LobbyFull when lobby reaches max players`() {
        val createResult = lobbyService.createLobby(hostId, "Test Lobby", 5, 3)
        assertTrue(createResult is Either.Right)
        val lobby = (createResult as Either.Right).value

        lobbyService.joinLobby(lobby.id, player2Id)
        lobbyService.joinLobby(lobby.id, player3Id)
        val result = lobbyService.joinLobby(lobby.id, player4Id)

        assertTrue(result is Either.Left)
        assertEquals(LobbyError.LobbyGameInProgress, (result as Either.Left).value)
    }

    @Test
    fun `joinLobby should automatically start match when maxPlayers is reached`() {
        val createResult = lobbyService.createLobby(hostId, "Test Lobby", 5, 3)
        assertTrue(createResult is Either.Right)
        val lobby = (createResult as Either.Right).value

        lobbyService.joinLobby(lobby.id, player2Id)
        val joinResult = lobbyService.joinLobby(lobby.id, player3Id)

        assertTrue(joinResult is Either.Right)
        val updatedLobby = lobbyService.getLobbyById(lobby.id)
        assertTrue(updatedLobby?.isStarted ?: false)

        val matches = repoMatches.findAll()
        assertEquals(1, matches.size)
    }

    @Test
    fun `joinLobby should fail with LobbyGameInProgress when game already started`() {
        val createResult = lobbyService.createLobby(hostId, "Test Lobby", 5, 3)
        assertTrue(createResult is Either.Right)
        val lobby = (createResult as Either.Right).value

        lobbyService.joinLobby(lobby.id, player2Id)
        lobbyService.joinLobby(lobby.id, player3Id)

        val result = lobbyService.joinLobby(lobby.id, player4Id)

        assertTrue(result is Either.Left)
        assertEquals(LobbyError.LobbyGameInProgress, (result as Either.Left).value)
    }

    @Test
    fun `leaveLobby should successfully remove player from lobby`() {
        val createResult = lobbyService.createLobby(hostId, "Test Lobby", 5, 4)
        assertTrue(createResult is Either.Right)
        val lobby = (createResult as Either.Right).value

        lobbyService.joinLobby(lobby.id, player2Id)
        val leaveResult = lobbyService.leaveLobby(lobby.id, player2Id)

        assertTrue(leaveResult is Either.Right)
        val updatedLobby = lobbyService.getLobbyById(lobby.id)
        assertEquals(1, updatedLobby?.numberOfPlayers)
    }

    @Test
    fun `leaveLobby should fail with LobbyNotFound when lobby does not exist`() {
        val result = lobbyService.leaveLobby(999, player2Id)

        assertTrue(result is Either.Left)
        assertEquals(LobbyError.LobbyNotFound, (result as Either.Left).value)
    }

    @Test
    fun `leaveLobby should fail with PlayerNotInLobby when player is not in lobby`() {
        val createResult = lobbyService.createLobby(hostId, "Test Lobby", 5, 3)
        assertTrue(createResult is Either.Right)
        val lobby = (createResult as Either.Right).value

        val result = lobbyService.leaveLobby(lobby.id, player2Id)

        assertTrue(result is Either.Left)
        assertEquals(LobbyError.PlayerNotInLobby, (result as Either.Left).value)
    }

    @Test
    fun `leaveLobby should delete lobby when host leaves and game not started`() {
        val createResult = lobbyService.createLobby(hostId, "Test Lobby", 5, 3)
        assertTrue(createResult is Either.Right)
        val lobby = (createResult as Either.Right).value

        val leaveResult = lobbyService.leaveLobby(lobby.id, hostId)

        assertTrue(leaveResult is Either.Right)
        val foundLobby = lobbyService.getLobbyById(lobby.id)
        assertNull(foundLobby)
    }

    @Test
    fun `leaveLobby should not delete lobby when non-host player leaves`() {
        val createResult = lobbyService.createLobby(hostId, "Test Lobby", 5, 4)
        assertTrue(createResult is Either.Right)
        val lobby = (createResult as Either.Right).value

        lobbyService.joinLobby(lobby.id, player2Id)
        lobbyService.leaveLobby(lobby.id, player2Id)

        val foundLobby = lobbyService.getLobbyById(lobby.id)
        assertNotNull(foundLobby)
        assertEquals(1, foundLobby?.numberOfPlayers)
    }

    @Test
    fun `leaveLobby should allow host to leave but not delete lobby when game started`() {
        val createResult = lobbyService.createLobby(hostId, "Test Lobby", 5, 3)
        assertTrue(createResult is Either.Right)
        val lobby = (createResult as Either.Right).value

        lobbyService.joinLobby(lobby.id, player2Id)
        lobbyService.joinLobby(lobby.id, player3Id)

        val leaveResult = lobbyService.leaveLobby(lobby.id, hostId)

        assertTrue(leaveResult is Either.Right)
        val foundLobby = lobbyService.getLobbyById(lobby.id)
        assertNotNull(foundLobby)
        assertEquals(2, foundLobby?.numberOfPlayers)
    }

    @Test
    fun `createLobby should accept maxPlayers of 2`() {
        val result = lobbyService.createLobby(hostId, "Small Lobby", 3, 2)

        assertTrue(result is Either.Right)
        val lobby = (result as Either.Right).value
        assertEquals(2, lobby.maxPlayers)
    }

    @Test
    fun `createLobby should accept maxPlayers of 6`() {
        val result = lobbyService.createLobby(hostId, "Large Lobby", 3, 6)

        assertTrue(result is Either.Right)
        val lobby = (result as Either.Right).value
        assertEquals(6, lobby.maxPlayers)
    }

    @Test
    fun `multiple players can create their own lobbies simultaneously`() {
        val lobby1 = lobbyService.createLobby(hostId, "Lobby 1", 3, 2)
        val lobby2 = lobbyService.createLobby(player2Id, "Lobby 2", 5, 3)
        val lobby3 = lobbyService.createLobby(player3Id, "Lobby 3", 4, 4)

        assertTrue(lobby1 is Either.Right)
        assertTrue(lobby2 is Either.Right)
        assertTrue(lobby3 is Either.Right)

        val allLobbies = lobbyService.getAllLobbies()
        assertEquals(3, allLobbies.size)
    }
}
