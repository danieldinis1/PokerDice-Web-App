package pt.isel.repositoryjdbi.mappers

import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.TokenValidationInformation
import pt.isel.repositoryjdbi.UserAndTokenModel
import java.sql.ResultSet

class UserAndTokenMapper : RowMapper<UserAndTokenModel> {
    override fun map(
        rs: ResultSet,
        ctx: StatementContext,
    ): UserAndTokenModel {
        return UserAndTokenModel(
            userId = rs.getInt("id"),
            username = rs.getString("username"),
            passwordValidation = PasswordValidationInformation(rs.getString("password")),
            balance = rs.getInt("balance"),
            totalBetsPlaced = rs.getInt("totalBets_placed"),
            tokenValidation = TokenValidationInformation(rs.getString("token_validation")),
            createdAt = rs.getTimestamp("created_at").time / 1000,
            lastUsedAt = rs.getTimestamp("last_used_at").time / 1000,
        )
    }
}
