package pt.isel.repositoryjdbi

import org.jdbi.v3.core.Handle
import pt.isel.domain.game.Dice.Companion.fromSymbol
import pt.isel.domain.game.Round
import pt.isel.repository.RepositoryRound

class RepositoryRoundJdbi(private val handle: Handle) : RepositoryRound {
    override fun createRound(
        matchId: Int,
        roundNumber: Int,
        playerTurn: String,
        bet: Int,
        totalTurns: Int,
    ): Int {
        val id =
            handle.createUpdate(
                """
            INSERT INTO dbo.rounds (matchId, round_number, player_turn, bet, total_turns, turns_played) 
            VALUES (:matchId, :roundNumber, :playerTurn, :bet, :totalTurns, 0)
            """,
            )
                .bind("matchId", matchId)
                .bind("roundNumber", roundNumber)
                .bind("playerTurn", playerTurn)
                .bind("bet", bet)
                .bind("totalTurns", totalTurns)
                .executeAndReturnGeneratedKeys()
                .mapTo(Int::class.java)
                .one()
        return id
    }

    override fun findById(id: Int): Round? =
        handle.createQuery("SELECT * FROM dbo.rounds WHERE id = :id")
            .bind("id", id)
            .mapTo(Round::class.java)
            .singleOrNull()

    override fun findAll(): List<Round> =
        handle.createQuery("SELECT * FROM dbo.rounds")
            .mapTo(Round::class.java)
            .list()

    override fun findByMatchId(matchId: Int): List<Round> =
        handle.createQuery("SELECT * FROM dbo.rounds WHERE matchId = :matchId ORDER BY round_number")
            .bind("matchId", matchId)
            .mapTo(Round::class.java)
            .list()

    override fun findByMatchIdAndRoundNumber(
        matchId: Int,
        roundNumber: Int,
    ): Round? =
        handle.createQuery("SELECT * FROM dbo.rounds WHERE matchId = :matchId AND round_number = :roundNumber")
            .bind("matchId", matchId)
            .bind("roundNumber", roundNumber)
            .mapTo(Round::class.java)
            .singleOrNull()

    override fun updatePlayerTurn(
        matchId: Int,
        roundNumber: Int,
        playerTurn: String,
    ) {
        handle.createUpdate(
            """
            UPDATE dbo.rounds 
            SET player_turn = :playerTurn
            WHERE matchId = :matchId AND round_number = :roundNumber
            """,
        ).bind("playerTurn", playerTurn)
            .bind("matchId", matchId)
            .bind("roundNumber", roundNumber)
            .execute()
    }

    override fun markAsFinished(
        matchId: Int,
        roundNumber: Int,
        winnerId: Int,
    ) {
        handle.createUpdate(
            """
            UPDATE dbo.rounds 
            SET is_finished = true, winner = :winnerId
            WHERE matchId = :matchId AND round_number = :roundNumber
            """,
        ).bind("winnerId", winnerId)
            .bind("matchId", matchId)
            .bind("roundNumber", roundNumber)
            .execute()
    }

    override fun getWinnerId(
        matchId: Int,
        roundNumber: Int,
    ): Int {
        val playerHands =
            handle.createQuery(
                "SELECT playerid, hand_rank, handtype FROM dbo.hands WHERE matchId = :matchId AND round_number = :roundNumber",
            )
                .bind("matchId", matchId)
                .bind("roundNumber", roundNumber)
                .map { rs, _ ->
                    val playerId = rs.getInt("playerid")
                    val handValue = rs.getInt("hand_rank")
                    val dice = rs.getString("handtype")
                    Triple(playerId, handValue, dice)
                }
                .list()
        if (playerHands.isEmpty()) {
            return 0
        }
        val maxValue = playerHands.maxOf { it.second }
        val winners =
            playerHands
                .filter { it.second == maxValue }
                .map { it.first to it.third }
        var result: List<Pair<Int, Int>> = winners.map { it.first to 0 }
        if (winners.size > 1) {
            val temp = winners.map { it.first to it.second.split(",").map { fromSymbol(it) } }
            result = temp.map { it.first to it.second.sumOf { it?.value ?: 0 } }
        }
        return result.maxBy { it.second }.first
    }

    override fun save(entity: Round) {
        handle.createUpdate(
            """
            UPDATE dbo.rounds
            SET matchId = :matchId, round_number = :roundNumber, winner = :winner, 
                bet = :bet, is_finished = :isFinished, player_turn = :playerTurn
            WHERE id = :id
            """,
        ).bind("matchId", entity.matchId)
            .bind("roundNumber", entity.roundNumber)
            .bind("winner", entity.winner)
            .bind("bet", entity.bet)
            .bind("isFinished", entity.isFinished)
            .bind("playerTurn", entity.playerTurn)
            .bind("id", entity.id)
            .execute()
    }

    override fun deleteById(id: Int) {
        handle.createUpdate("DELETE FROM dbo.rounds WHERE id = :id")
            .bind("id", id)
            .execute()
    }

    override fun clear() {
        handle.createUpdate("DELETE FROM dbo.rounds").execute()
    }

    override fun getPlayersInMatch(matchId: Int): List<String> {
        return handle.createQuery(
            """
            SELECT u.username 
            FROM dbo.MATCH_PLAYERS mp
            JOIN dbo.USERS u ON mp.playerId = u.id
            WHERE mp.matchId = :matchId
            ORDER BY mp.playerId
            """,
        )
            .bind("matchId", matchId)
            .mapTo(String::class.java)
            .list()
    }

    override fun getNextPlayerInTurn(
        matchId: Int,
        currentPlayer: String,
    ): String? {
        val players = getPlayersInMatch(matchId)
        if (players.isEmpty()) return null

        val currentIndex = players.indexOf(currentPlayer)
        if (currentIndex == -1) return players.firstOrNull()

        val nextIndex = (currentIndex + 1) % players.size
        return players[nextIndex]
    }

    override fun incrementTurnsPlayed(
        matchId: Int,
        roundNumber: Int,
    ) {
        handle.createUpdate(
            """
            UPDATE dbo.rounds 
            SET turns_played = turns_played + 1
            WHERE matchId = :matchId AND round_number = :roundNumber
            """,
        )
            .bind("matchId", matchId)
            .bind("roundNumber", roundNumber)
            .execute()
    }

    override fun removePlayerFromMatch(
        matchId: Int,
        playerId: Int,
    ): Boolean {
        val rowsDeleted =
            handle.createUpdate(
                """
                DELETE FROM dbo.MATCH_PLAYERS 
                WHERE matchId = :matchId AND playerId = :playerId
                """,
            )
                .bind("matchId", matchId)
                .bind("playerId", playerId)
                .execute()
        return rowsDeleted > 0
    }

    override fun updateTotalTurns(
        matchId: Int,
        roundNumber: Int,
        totalTurns: Int,
    ) {
        handle.createUpdate(
            """
            UPDATE dbo.rounds 
            SET total_turns = :totalTurns
            WHERE matchId = :matchId AND round_number = :roundNumber
            """,
        )
            .bind("totalTurns", totalTurns)
            .bind("matchId", matchId)
            .bind("roundNumber", roundNumber)
            .execute()
    }

    override fun incrementPlayerCoinsWon(
        matchId: Int,
        playerId: Int,
        amount: Int,
    ) {
        handle.createUpdate(
            """
            UPDATE dbo.MATCH_PLAYERS 
            SET coins_won = coins_won + :amount
            WHERE matchId = :matchId AND playerId = :playerId
            """,
        )
            .bind("amount", amount)
            .bind("matchId", matchId)
            .bind("playerId", playerId)
            .execute()
    }

    override fun getPlayerWithMostCoinsWon(matchId: Int): Int? {
        val topPlayers =
            handle.createQuery(
                """
            SELECT playerId, coins_won
            FROM dbo.MATCH_PLAYERS 
            WHERE matchId = :matchId 
            ORDER BY coins_won DESC 
            LIMIT 2 
            """,
            )
                .bind("matchId", matchId)
                .map { rs, _ ->
                    Pair(rs.getInt("playerId"), rs.getInt("coins_won"))
                }
                .list()

        // Se não houver jogadores, retorna null
        if (topPlayers.isEmpty()) {
            return null
        }

        // Se houver apenas 1 jogador, ele é o vencedor
        if (topPlayers.size == 1) {
            return topPlayers[0].first
        }

        // Se os 2 primeiros têm o mesmo coins_won = empate (retorna null)
        if (topPlayers[0].second == topPlayers[1].second) {
            return null // Empate - winnerId será NULL na tabela
        }

        // Caso contrário, retorna o primeiro (vencedor único)
        return topPlayers[0].first
    }
}
