package pt.isel.repositoryjdbi

import org.jdbi.v3.core.Handle
import pt.isel.domain.game.GameHand
import pt.isel.repository.RepositoryGameHand

class RepositoryGameHandJdbi(private val handle: Handle) : RepositoryGameHand {
    override fun createHand(
        matchId: Int,
        roundNumber: Int,
        playerId: Int,
        handType: String,
        handRank: Int,
        rollsRemaining: Int,
    ): Int {
        return handle.createUpdate(
            "INSERT INTO dbo.HANDS (matchId, round_number, playerId, handType, hand_rank, rolls_remaining) " +
                "VALUES (:matchId, :roundNumber, :playerId, :handType, :handRank, :rollsRemaining)",
        )
            .bind("matchId", matchId)
            .bind("roundNumber", roundNumber)
            .bind("playerId", playerId)
            .bind("handType", handType)
            .bind("handRank", handRank)
            .bind("rollsRemaining", rollsRemaining)
            .executeAndReturnGeneratedKeys()
            .mapTo(Int::class.java)
            .one()
    }

    override fun findById(id: Int): GameHand? {
        return handle.createQuery(
            "SELECT id, matchId, round_number, playerId, handType, hand_rank, rolls_remaining " +
                "FROM dbo.HANDS WHERE id = :id",
        )
            .bind("id", id)
            .mapTo(GameHand::class.java)
            .findOne()
            .orElse(null)
    }

    override fun findByMatchAndRound(
        matchId: Int,
        roundNumber: Int,
    ): List<GameHand> {
        return handle.createQuery(
            "SELECT id, matchId, round_number, playerId, handType, hand_rank, rolls_remaining " +
                "FROM dbo.HANDS WHERE matchId = :matchId AND round_number = :roundNumber",
        )
            .bind("matchId", matchId)
            .bind("roundNumber", roundNumber)
            .mapTo(GameHand::class.java)
            .list()
    }

    override fun findByPlayerInRound(
        matchId: Int,
        roundNumber: Int,
        playerId: Int,
    ): GameHand? {
        return handle.createQuery(
            "SELECT id, matchId, round_number, playerId, handType, hand_rank, rolls_remaining " +
                "FROM dbo.HANDS WHERE matchId = :matchId AND round_number = :roundNumber AND playerId = :playerId",
        )
            .bind("matchId", matchId)
            .bind("roundNumber", roundNumber)
            .bind("playerId", playerId)
            .mapTo(GameHand::class.java)
            .findOne()
            .orElse(null)
    }

    override fun updateHand(
        id: Int,
        handType: String,
        handRank: Int,
        rollsRemaining: Int,
    ): Boolean {
        return handle.createUpdate(
            "UPDATE dbo.HANDS SET handType = :handType, hand_rank = :handRank, rolls_remaining = :rollsRemaining " +
                "WHERE id = :id",
        )
            .bind("id", id)
            .bind("handType", handType)
            .bind("handRank", handRank)
            .bind("rollsRemaining", rollsRemaining)
            .execute() > 0
    }

    override fun deletePlayerHandInRound(
        matchId: Int,
        roundNumber: Int,
        playerId: Int,
    ): Boolean {
        return handle.createUpdate(
            "DELETE FROM dbo.HANDS WHERE matchId = :matchId AND round_number = :roundNumber AND playerId = :playerId",
        )
            .bind("matchId", matchId)
            .bind("roundNumber", roundNumber)
            .bind("playerId", playerId)
            .execute() > 0
    }
}
