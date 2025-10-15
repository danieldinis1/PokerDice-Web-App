package pt.isel.repositoryjdbi.mappers

import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
import pt.isel.domain.game.Round
import java.sql.ResultSet

class RoundMapper : RowMapper<Round> {
    override fun map(
        rs: ResultSet,
        ctx: StatementContext?,
    ): Round {
        return Round(
            id = rs.getInt("id"),
            matchId = rs.getInt("matchId"),
            roundNumber = rs.getInt("round_number"),
            totalTurns = rs.getInt("total_turns"),
            turnsPlayed = rs.getInt("turns_played"),
            winner = rs.getObject("winner") as Int?,
            bet = rs.getInt("bet"),
            isFinished = rs.getBoolean("is_finished"),
            playerTurn = rs.getString("player_turn"),
        )
    }
}
