package pt.isel.repositoryjdbi

import org.jdbi.v3.core.Jdbi
import org.jdbi.v3.core.kotlin.KotlinPlugin
import org.jdbi.v3.postgres.PostgresPlugin
import pt.isel.domain.Invite
import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.PlayerInfoModel
import pt.isel.domain.TokenValidationInformation
import pt.isel.domain.User
import pt.isel.domain.game.GameHand
import pt.isel.domain.game.Match
import pt.isel.domain.game.Round
import pt.isel.repositoryjdbi.mappers.GameHandMapper
import pt.isel.repositoryjdbi.mappers.InstantMapper
import pt.isel.repositoryjdbi.mappers.InviteMapper
import pt.isel.repositoryjdbi.mappers.MatchMapper
import pt.isel.repositoryjdbi.mappers.PasswordValidationInformationMapper
import pt.isel.repositoryjdbi.mappers.PlayerInfoMapper
import pt.isel.repositoryjdbi.mappers.RoundMapper
import pt.isel.repositoryjdbi.mappers.TokenValidationInformationMapper
import pt.isel.repositoryjdbi.mappers.UserMapper
import java.time.Instant

fun Jdbi.configureWithAppRequirements(): Jdbi {
    installPlugin(KotlinPlugin())
    installPlugin(PostgresPlugin())
    registerRowMapper(User::class.java, UserMapper())
    registerRowMapper(Invite::class.java, InviteMapper())
    registerRowMapper(Match::class.java, MatchMapper())
    registerRowMapper(Round::class.java, RoundMapper())
    registerRowMapper(PlayerInfoModel::class.java, PlayerInfoMapper())
    registerRowMapper(GameHand::class.java, GameHandMapper())
    registerColumnMapper(PasswordValidationInformation::class.java, PasswordValidationInformationMapper())
    registerColumnMapper(TokenValidationInformation::class.java, TokenValidationInformationMapper())
    registerColumnMapper(Instant::class.java, InstantMapper())
    return this
}
