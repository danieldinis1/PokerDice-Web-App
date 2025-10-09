package pt.isel.repositoryjdbi.mappers

import org.jdbi.v3.core.mapper.ColumnMapper
import org.jdbi.v3.core.statement.StatementContext
import pt.isel.domain.TokenValidationInformation
import java.sql.ResultSet
import java.sql.SQLException

class TokenValidationInformationMapper : ColumnMapper<TokenValidationInformation> {
    @Throws(SQLException::class)
    override fun map(
        r: ResultSet,
        columnNumber: Int,
        ctx: StatementContext?,
    ): TokenValidationInformation = TokenValidationInformation(r.getString(columnNumber))
}
