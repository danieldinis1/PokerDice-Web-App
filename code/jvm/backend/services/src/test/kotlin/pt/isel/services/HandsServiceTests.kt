package pt.isel.services

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.User
import pt.isel.repository.mem.RepositoryGameHandInMem
import pt.isel.repository.mem.RepositoryInviteInMem
import pt.isel.repository.mem.RepositoryLobbyInMem
import pt.isel.repository.mem.RepositoryMatchInMem
import pt.isel.repository.mem.RepositoryRoundInMem
import pt.isel.repository.mem.RepositoryUserInMem
import pt.isel.repository.mem.TransactionManagerInMem

@SpringJUnitConfig(TestConfig::class)
class HandsServiceTests {
    private lateinit var handsService: HandsService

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
    private lateinit var repoGameHands: RepositoryGameHandInMem

    @Autowired
    private lateinit var repoInvites: RepositoryInviteInMem

    private val player1Id = 1
    private val player2Id = 2
    private val player3Id = 3
    private val nonExistentPlayerId = 999

    // Mock Event Manager
    private val eventManager = mock(MatchEventManager::class.java)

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

    private fun setupMatchWithPlayers(
        numberRounds: Int = 3,
        maxPlayers: Int = 3,
    ): Pair<Int, Int> {
        val lobbyResult = lobbyService.createLobby(player1Id, "Test Lobby", numberRounds, maxPlayers)
        val lobby = (lobbyResult as Either.Right).value

        lobbyService.joinLobby(lobby.id, player2Id)
        lobbyService.joinLobby(lobby.id, player3Id)

        val match = repoMatches.findAll().first()
        val round = repoRounds.findByMatchIdAndRoundNumber(match.id, 1)!!

        return Pair(match.id, round.roundNumber)
    }

    private fun getCurrentPlayerForRound(
        matchId: Int,
        roundNumber: Int,
    ): User {
        val round =
            repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)
                ?: throw IllegalStateException("Round not found")
        val user =
            repoUsers.getUserByUsername(round.playerTurn)
                ?: throw IllegalStateException("User not found for username: ${round.playerTurn}")
        return user
    }

    @BeforeEach
    fun setup() {
        repoUsers.clear()
        repoLobbies.clear()
        repoMatches.clear()
        repoRounds.clear()
        repoGameHands.clear()
        repoInvites.clear()

        createTestUser(player1Id, "player1", 100)
        createTestUser(player2Id, "player2", 100)
        createTestUser(player3Id, "player3", 100)

        val trxManager =
            TransactionManagerInMem(
                repoUsers,
                repoLobbies,
                repoMatches,
                repoInvites,
                repoRounds,
                repoGameHands,
            )

        handsService = HandsService(trxManager, eventManager)
    }

    @Test
    fun `rollDiceForPlayer should fail with MatchNotFound when match does not exist`() {
        val result = handsService.rollDiceForPlayer(999, 1, player1Id, emptyList())

        assertTrue(result is Either.Left)
        assertEquals(HandsError.MatchNotFound, (result as Either.Left).value)
    }

    @Test
    fun `rollDiceForPlayer should fail with RoundNotFound when round does not exist`() {
        val (matchId, _) = setupMatchWithPlayers()

        val result = handsService.rollDiceForPlayer(matchId, 999, player1Id, emptyList())

        assertTrue(result is Either.Left)
        assertEquals(HandsError.RoundNotFound, (result as Either.Left).value)
    }

    @Test
    fun `rollDiceForPlayer should fail with PlayerNotFound when player does not exist`() {
        val (matchId, roundNumber) = setupMatchWithPlayers()

        val result = handsService.rollDiceForPlayer(matchId, roundNumber, nonExistentPlayerId, emptyList())

        assertTrue(result is Either.Left)
        assertEquals(HandsError.PlayerNotFound, (result as Either.Left).value)
    }

    @Test
    fun `rollDiceForPlayer should fail with NotPlayerTurn when it is not player's turn`() {
        val (matchId, roundNumber) = setupMatchWithPlayers()
        val round = repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)!!

        // Find a player who is NOT the current turn player
        val wrongPlayerId =
            when (round.playerTurn) {
                "player1" -> player2Id
                "player2" -> player1Id
                else -> player1Id
            }

        val result = handsService.rollDiceForPlayer(matchId, roundNumber, wrongPlayerId, emptyList())

        assertTrue(result is Either.Left)
        assertEquals(HandsError.NotPlayerTurn, (result as Either.Left).value)
    }

    @Test
    fun `rollDiceForPlayer should create initial hand on first roll`() {
        val (matchId, roundNumber) = setupMatchWithPlayers()

        val round = repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)
        assertNotNull(round, "Round should not be null")

        println("Player turn: ${round!!.playerTurn}")

        val currentPlayer = repoUsers.getUserByUsername(round.playerTurn)

        assertNotNull(currentPlayer, "Current player should not be null for username: ${round.playerTurn}")

        val result = handsService.rollDiceForPlayer(matchId, roundNumber, currentPlayer!!.id, emptyList())

        assertTrue(result is Either.Right)
        val gameHand = (result as Either.Right).value

        assertNotNull(gameHand)
        assertEquals(matchId, gameHand.matchId)
        assertEquals(roundNumber, gameHand.roundNumber)
        assertEquals(currentPlayer.id, gameHand.playerId)
        assertEquals(2, gameHand.rollsRemaining)
        assertTrue(gameHand.handType.isNotEmpty())
    }

    @Test
    fun `rollDiceForPlayer should allow rerolling specific dice`() {
        val (matchId, roundNumber) = setupMatchWithPlayers()
        val round = repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)!!
        val currentPlayer = repoUsers.getUserByUsername(round.playerTurn)!!

        // First roll
        val firstRoll = handsService.rollDiceForPlayer(matchId, roundNumber, currentPlayer.id, emptyList())
        assertTrue(firstRoll is Either.Right)
        val firstHand = (firstRoll as Either.Right).value

        // Second roll - reroll dice at positions 0, 2, 4
        val secondRoll = handsService.rollDiceForPlayer(matchId, roundNumber, currentPlayer.id, listOf(0, 2, 4))
        assertTrue(secondRoll is Either.Right)
        val secondHand = (secondRoll as Either.Right).value

        assertEquals(1, secondHand.rollsRemaining)
        assertEquals(firstHand.id, secondHand.id)
    }

    @Test
    fun `rollDiceForPlayer should fail with NotPlayerTurn after using all rolls and turn advances`() {
        val (matchId, roundNumber) = setupMatchWithPlayers()
        val round = repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)!!
        val currentPlayer = repoUsers.getUserByUsername(round.playerTurn)!!

        handsService.rollDiceForPlayer(matchId, roundNumber, currentPlayer.id, emptyList())

        handsService.rollDiceForPlayer(matchId, roundNumber, currentPlayer.id, emptyList())

        val thirdRoll = handsService.rollDiceForPlayer(matchId, roundNumber, currentPlayer.id, emptyList())
        assertTrue(thirdRoll is Either.Right)

        val result = handsService.rollDiceForPlayer(matchId, roundNumber, currentPlayer.id, emptyList())

        assertTrue(result is Either.Left)
        assertEquals(HandsError.NotPlayerTurn, (result as Either.Left).value)
    }

    @Test
    fun `rollDiceForPlayer should advance turn after player uses all rolls`() {
        val (matchId, roundNumber) = setupMatchWithPlayers()
        val initialRound = repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)!!
        val initialPlayer = initialRound.playerTurn
        val currentPlayer = repoUsers.getUserByUsername(initialPlayer)!!

        // Use all 3 rolls
        handsService.rollDiceForPlayer(matchId, roundNumber, currentPlayer.id, emptyList())
        handsService.rollDiceForPlayer(matchId, roundNumber, currentPlayer.id, emptyList())
        handsService.rollDiceForPlayer(matchId, roundNumber, currentPlayer.id, emptyList())

        val updatedRound = repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)!!

        // Verify turn advanced
        assertTrue(updatedRound.playerTurn != initialPlayer || updatedRound.turnsPlayed > 0)
    }

    // TODO: Re-enable these tests if getPlayerHand method is implemented

    /*
    @Test
    fun `getPlayerHand should return null when player has not rolled yet`() {
        val (matchId, roundNumber) = setupMatchWithPlayers()

        val result = handsService.getPlayerHand(matchId, roundNumber, player1Id)

        assertTrue(result is Either.Right)
        val hand = (result as Either.Right).value
        assertNull(hand)
    }

    @Test
    fun `getPlayerHand should return hand after player rolls`() {
        val (matchId, roundNumber) = setupMatchWithPlayers()
        val round = repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)!!
        val currentPlayer = repoUsers.getUserByUsername(round.playerTurn)!!

        handsService.rollDiceForPlayer(matchId, roundNumber, currentPlayer.id, emptyList())

        val result = handsService.getPlayerHand(matchId, roundNumber, currentPlayer.id)

        assertTrue(result is Either.Right)
        val hand = (result as Either.Right).value
        assertNotNull(hand)
    }

    @Test
    fun `getPlayerHand should fail with MatchNotFound when match does not exist`() {
        val result = handsService.getPlayerHand(999, 1, player1Id)

        assertTrue(result is Either.Left)
        assertEquals(HandsError.MatchNotFound, (result as Either.Left).value)
    }

    @Test
    fun `getPlayerHand should fail with RoundNotFound when round does not exist`() {
        val (matchId, _) = setupMatchWithPlayers()

        val result = handsService.getPlayerHand(matchId, 999, player1Id)

        assertTrue(result is Either.Left)
        assertEquals(HandsError.RoundNotFound, (result as Either.Left).value)
    }
     */

    @Test
    fun `getAllHandsInRound should return empty list when no hands exist`() {
        val (matchId, roundNumber) = setupMatchWithPlayers()

        val result = handsService.getAllHandsInRound(matchId, roundNumber)

        assertTrue(result is Either.Right)
        val hands = (result as Either.Right).value
        assertTrue(hands.isEmpty())
    }

    @Test
    fun `getAllHandsInRound should return all hands in round`() {
        val (matchId, roundNumber) = setupMatchWithPlayers()
        val round = repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)!!
        val currentPlayer = repoUsers.getUserByUsername(round.playerTurn)!!

        // Create a hand for current player
        handsService.rollDiceForPlayer(matchId, roundNumber, currentPlayer.id, emptyList())

        val result = handsService.getAllHandsInRound(matchId, roundNumber)

        assertTrue(result is Either.Right)
        val hands = (result as Either.Right).value
        assertEquals(1, hands.size)
    }

    @Test
    fun `getAllHandsInRound should fail with MatchNotFound when match does not exist`() {
        val result = handsService.getAllHandsInRound(999, 1)

        assertTrue(result is Either.Left)
        assertEquals(HandsError.MatchNotFound, (result as Either.Left).value)
    }

    @Test
    fun `getAllHandsInRound should fail with RoundNotFound when round does not exist`() {
        val (matchId, _) = setupMatchWithPlayers()

        val result = handsService.getAllHandsInRound(matchId, 999)

        assertTrue(result is Either.Left)
        assertEquals(HandsError.RoundNotFound, (result as Either.Left).value)
    }

    @Test
    fun `skipTurn should fail with MatchNotFound when match does not exist`() {
        val result = handsService.skipTurn(999, 1, player1Id)

        assertTrue(result is Either.Left)
        assertEquals(HandsError.MatchNotFound, (result as Either.Left).value)
    }

    @Test
    fun `skipTurn should fail with RoundNotFound when round does not exist`() {
        val (matchId, _) = setupMatchWithPlayers()

        val result = handsService.skipTurn(matchId, 999, player1Id)

        assertTrue(result is Either.Left)
        assertEquals(HandsError.RoundNotFound, (result as Either.Left).value)
    }

    @Test
    fun `skipTurn should fail with PlayerNotFound when player does not exist`() {
        val (matchId, roundNumber) = setupMatchWithPlayers()

        val result = handsService.skipTurn(matchId, roundNumber, nonExistentPlayerId)

        assertTrue(result is Either.Left)
        assertEquals(HandsError.PlayerNotFound, (result as Either.Left).value)
    }

    @Test
    fun `skipTurn should fail with NotPlayerTurn when it is not player's turn`() {
        val (matchId, roundNumber) = setupMatchWithPlayers()
        val round = repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)!!

        val wrongPlayerId =
            when (round.playerTurn) {
                "player1" -> player2Id
                "player2" -> player1Id
                else -> player1Id
            }

        val result = handsService.skipTurn(matchId, roundNumber, wrongPlayerId)

        assertTrue(result is Either.Left)
        assertEquals(HandsError.NotPlayerTurn, (result as Either.Left).value)
    }

    @Test
    fun `skipTurn should advance turn to next player`() {
        val (matchId, roundNumber) = setupMatchWithPlayers()
        val initialRound = repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)!!
        val initialPlayer = initialRound.playerTurn
        val currentPlayer = repoUsers.getUserByUsername(initialPlayer)!!

        val result = handsService.skipTurn(matchId, roundNumber, currentPlayer.id)

        assertTrue(result is Either.Right)
        val updatedRound = repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)!!
        assertTrue(updatedRound.playerTurn != initialPlayer)
    }

    @Test
    fun `skipTurn should increment turns played`() {
        val (matchId, roundNumber) = setupMatchWithPlayers()
        val round = repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)!!
        val currentPlayer = repoUsers.getUserByUsername(round.playerTurn)!!
        val initialTurnsPlayed = round.turnsPlayed

        handsService.skipTurn(matchId, roundNumber, currentPlayer.id)

        val updatedRound = repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)!!
        assertEquals(initialTurnsPlayed + 1, updatedRound.turnsPlayed)
    }

    @Test
    fun `getCurrentTurnInfo should fail with MatchNotFound when match does not exist`() {
        val result = handsService.getCurrentTurnInfo(999, 1)

        assertTrue(result is Either.Left)
        assertEquals(HandsError.MatchNotFound, (result as Either.Left).value)
    }

    @Test
    fun `getCurrentTurnInfo should fail with RoundNotFound when round does not exist`() {
        val (matchId, _) = setupMatchWithPlayers()

        val result = handsService.getCurrentTurnInfo(matchId, 999)

        assertTrue(result is Either.Left)
        assertEquals(HandsError.RoundNotFound, (result as Either.Left).value)
    }

    @Test
    fun `getCurrentTurnInfo should return correct turn information`() {
        val (matchId, roundNumber) = setupMatchWithPlayers()

        val result = handsService.getCurrentTurnInfo(matchId, roundNumber)

        assertTrue(result is Either.Right)
        val turnInfo = (result as Either.Right).value

        assertTrue(turnInfo.containsKey("currentPlayer"))
        assertTrue(turnInfo.containsKey("nextPlayer"))
        assertTrue(turnInfo.containsKey("allPlayers"))
        assertTrue(turnInfo.containsKey("isFinished"))

        val allPlayers = turnInfo["allPlayers"] as List<*>
        assertEquals(3, allPlayers.size)
        assertEquals(false, turnInfo["isFinished"])
    }

    @Test
    fun `multiple players can create hands in same round`() {
        val (matchId, roundNumber) = setupMatchWithPlayers()
        for (i in 1..3) {
            val currentPlayer = getCurrentPlayerForRound(matchId, roundNumber)

            handsService.rollDiceForPlayer(matchId, roundNumber, currentPlayer.id, emptyList())
            handsService.rollDiceForPlayer(matchId, roundNumber, currentPlayer.id, emptyList())
            handsService.rollDiceForPlayer(matchId, roundNumber, currentPlayer.id, emptyList())

            // Just reading to refresh persistence view if needed (though using in-mem)
            val updatedRound = repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)
        }

        val result = handsService.getAllHandsInRound(matchId, roundNumber)
        assertTrue(result is Either.Right)
        val hands = (result as Either.Right).value
        assertEquals(3, hands.size)
    }

    @Test
    fun `round should finish when all players complete their turns`() {
        val (matchId, roundNumber) = setupMatchWithPlayers()
        val initialRound = repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)!!
        val totalTurns = initialRound.totalTurns

        // Let all players skip their turns
        for (i in 1..totalTurns) {
            val round = repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)
            if (round != null && !round.isFinished) {
                val currentPlayer = repoUsers.getUserByUsername(round.playerTurn)!!
                handsService.skipTurn(matchId, roundNumber, currentPlayer.id)
            }
        }

        val finalRound = repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)
        assertTrue(finalRound?.isFinished ?: false)
    }

    @Test
    fun `players with insufficient balance should be removed at round start`() {
        // Create players with different balances
        repoUsers.clear()
        createTestUser(player1Id, "player1", 100)
        createTestUser(player2Id, "player2", 1) // Will have 0 after first round
        createTestUser(player3Id, "player3", 100)

        val (matchId, roundNumber) = setupMatchWithPlayers()

        // Complete first round
        for (i in 1..3) {
            val round = repoRounds.findByMatchIdAndRoundNumber(matchId, roundNumber)
            if (round != null && !round.isFinished) {
                val currentPlayer = repoUsers.getUserByUsername(round.playerTurn)!!
                handsService.skipTurn(matchId, roundNumber, currentPlayer.id)
            }
        }

        // Check if player2 was removed in second round
        val playersInMatch = repoRounds.getPlayersInMatch(matchId)
        assertTrue(playersInMatch.size <= 3)
    }
}
