package pt.isel.repositoryjdbi.mappers

import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
import pt.isel.domain.PlayerInfoModel
import java.sql.ResultSet

class PlayerInfoMapper : RowMapper<PlayerInfoModel> {
    override fun map(
        rs: ResultSet,
        ctx: StatementContext,
    ): PlayerInfoModel {
        return PlayerInfoModel(
            id = rs.getInt("playerId"),
            name = rs.getString("username"),
            hand = rs.getString("handType"),
            handRank = rs.getString("hand_rank"),
        )
    }
}
