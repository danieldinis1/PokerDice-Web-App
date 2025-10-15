package pt.isel.repositoryjdbi.mappers

import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
import pt.isel.domain.Invite
import java.sql.ResultSet

class InviteMapper : RowMapper<Invite> {
    override fun map(
        rs: ResultSet,
        ctx: StatementContext?,
    ): Invite {
        return Invite(
            id = rs.getInt("id"),
            code = rs.getString("code"),
            creatorId = rs.getInt("creatorId"),
            createdAt = rs.getTimestamp("created_at").toInstant(),
            expiresAt = rs.getTimestamp("expires_at").toInstant(),
        )
    }
}
