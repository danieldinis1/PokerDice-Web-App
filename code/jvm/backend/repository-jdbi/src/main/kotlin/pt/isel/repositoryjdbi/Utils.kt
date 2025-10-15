package pt.isel.repositoryjdbi

import org.jdbi.v3.core.Jdbi
import org.jdbi.v3.core.kotlin.KotlinPlugin
import org.jdbi.v3.core.mapper.reflect.ConstructorMapper
import org.jdbi.v3.postgres.PostgresPlugin
import pt.isel.domain.Invite
import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.TokenValidationInformation
import pt.isel.domain.User
import pt.isel.domain.game.Match
import pt.isel.repositoryjdbi.mappers.InstantMapper
import pt.isel.repositoryjdbi.mappers.InviteMapper
import pt.isel.repositoryjdbi.mappers.MatchMapper
import pt.isel.repositoryjdbi.mappers.PasswordValidationInformationMapper
import pt.isel.repositoryjdbi.mappers.TokenValidationInformationMapper
import java.time.Instant

fun Jdbi.configureWithAppRequirements(): Jdbi {
    installPlugin(KotlinPlugin())
    installPlugin(PostgresPlugin())
    registerRowMapper(ConstructorMapper.factory(User::class.java))
    registerRowMapper(Invite::class.java, InviteMapper())
    registerRowMapper(Match::class.java, MatchMapper())
    registerColumnMapper(PasswordValidationInformation::class.java, PasswordValidationInformationMapper())
    registerColumnMapper(TokenValidationInformation::class.java, TokenValidationInformationMapper())
    registerColumnMapper(Instant::class.java, InstantMapper())
    return this
}
