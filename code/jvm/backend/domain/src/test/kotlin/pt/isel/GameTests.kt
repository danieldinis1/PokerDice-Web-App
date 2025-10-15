package pt.isel

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.User
import pt.isel.domain.game.Dice
import pt.isel.domain.game.GameRound
import pt.isel.domain.game.Hand
import pt.isel.domain.game.Hold
import pt.isel.domain.game.Match
import pt.isel.domain.game.Player
import pt.isel.domain.game.Rank

class GameTests {
    @Test
    fun `roll returns a valid Dice`() {
        repeat(100) {
            val dice = Dice.roll()
            assertTrue(Dice.entries.contains(dice))
        }
    }

    @Test
    fun `fromSymbol returns correct Dice`() {
        for (dice in Dice.entries) {
            assertEquals(dice, Dice.fromSymbol(dice.symbol))
        }
        assertNull(Dice.fromSymbol("X"))
    }

    @Test
    fun `create a Match and join 1 player`() {
        val user1 = User(1, "user1", PasswordValidationInformation("12345"), 1)
        val user2 = User(2, "user2", PasswordValidationInformation("12345"), 1)
        val match = Match(id = 1, lobbyId = 1, maxRounds = 3)
        // Add first player as host
        match.players.add(Player(user1, 1, true))
        // Join second player
        match.join(user2, 1)
        assertEquals(2, match.players.size)
        assertEquals("user1", match.players[0].player.username)
        assertEquals("user2", match.players[1].player.username)
        assertTrue(match.players[0].isHost)
        assertFalse(match.players[1].isHost)
    }

    @Test
    fun `rank detects five of a kind`() {
        val hand = Hand(Array(5) { Dice.ACE }, List(5) { Hold.ROLL })
        assertEquals(Rank.FIVE_OF_A_KIND, hand.rank)
    }

    // TODO() Fix this gamble test

/**
     @Test
     fun `rollHand only rolls dices marked as ROLL`() {
     val initial = arrayOf(Dice.ACE, Dice.KING, Dice.QUEEN, Dice.JACK, Dice.TEN)
     val hand = Hand(initial.copyOf(), listOf(Hold.HOLD, Hold.ROLL, Hold.HOLD, Hold.ROLL, Hold.HOLD))
     val before = hand.dices.copyOf()
     hand.rollHand()
     assertEquals(before[0], hand.dices[0])
     assertNotEquals(before[1], hand.dices[1])
     assertEquals(before[2], hand.dices[2])
     assertNotEquals(before[3], hand.dices[3])
     assertEquals(before[4], hand.dices[4])
     }
*/

    @Test
    fun `isStraight detects valid straight`() {
        val hand = Hand(arrayOf(Dice.NINE, Dice.TEN, Dice.JACK, Dice.QUEEN, Dice.KING), List(5) { Hold.ROLL })
        assertTrue(hand.rank == Rank.STRAIGHT)
    }

    @Test
    fun `Player roundRoll updates hand`() {
        val user = User(1, "test", PasswordValidationInformation("12345"), 1)
        val player = Player(user, 10, false)
        player.hand.dices = Array(5) { Dice.ACE }
        player.roundRoll()
        assertEquals(5, player.hand.dices.size)
        assertTrue(player.hand.dices.all { Dice.entries.contains(it) })
    }

    @Test
    fun `Round play determines winner and rewards pot`() {
        val p1 = Player(User(1, "A", PasswordValidationInformation("12345"), 1), 1, false)
        val p2 = Player(User(2, "B", PasswordValidationInformation("12345"), 1), 1, false)
        val round = GameRound(listOf(p1, p2), 0)
        val winner = round.play()
        assertTrue(listOf(p1, p2).contains(winner))
        assertTrue(winner.player.balance >= 1)
    }
}
