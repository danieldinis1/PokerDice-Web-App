package pt.isel.repositoryjdbi.mappers

import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
import pt.isel.domain.game.GameHand
import java.sql.ResultSet

class GameHandMapper : RowMapper<GameHand> {
    override fun map(
        rs: ResultSet,
        ctx: StatementContext,
    ): GameHand {
        return GameHand(
            id = rs.getInt("id"),
            matchId = rs.getInt("matchId"),
            roundNumber = rs.getInt("round_number"),
            playerId = rs.getInt("playerId"),
            handType = rs.getString("handType"),
            handRank = rs.getInt("hand_rank"),
            rollsRemaining = rs.getInt("rolls_remaining"),
        )
    }
}
