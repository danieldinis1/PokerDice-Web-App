package pt.isel.repositoryjdbi.mappers

import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
import pt.isel.domain.game.Match
import java.sql.ResultSet

class MatchMapper : RowMapper<Match> {
    override fun map(
        rs: ResultSet,
        ctx: StatementContext?,
    ): Match {
        return Match(
            id = rs.getInt("id"),
            lobbyId = rs.getInt("lobbyId"),
            currentRound = rs.getInt("current_round"),
            maxRounds = rs.getInt("max_rounds"),
        ).apply {
            winnerId = rs.getObject("winnerId") as Int?
        }
    }
}
