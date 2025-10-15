package pt.isel.repositoryjdbi

import org.jdbi.v3.core.Handle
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
}
