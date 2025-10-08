package pt.isel.repositoryjdbi.mappers

import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.User
import java.sql.ResultSet

class UserMapper : RowMapper<User> {
    override fun map(
        rs: ResultSet,
        ctx: StatementContext,
    ): User =
        User(
            id = rs.getInt("id"),
            passwordValidationInfo = PasswordValidationInformation(rs.getString("password")),
            username = rs.getString("username"),
            balance = rs.getInt("balance"),
        )
}
