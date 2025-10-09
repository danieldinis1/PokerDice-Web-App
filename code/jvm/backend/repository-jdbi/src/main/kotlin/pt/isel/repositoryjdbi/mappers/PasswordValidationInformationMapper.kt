package pt.isel.repositoryjdbi.mappers

import org.jdbi.v3.core.mapper.ColumnMapper
import org.jdbi.v3.core.statement.StatementContext
import pt.isel.domain.PasswordValidationInformation
import java.sql.ResultSet
import java.sql.SQLException

class PasswordValidationInformationMapper : ColumnMapper<PasswordValidationInformation> {
    @Throws(SQLException::class)
    override fun map(
        r: ResultSet,
        columnNumber: Int,
        ctx: StatementContext?,
    ): PasswordValidationInformation = PasswordValidationInformation(r.getString(columnNumber))
}
