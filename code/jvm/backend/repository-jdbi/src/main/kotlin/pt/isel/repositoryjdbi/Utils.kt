package pt.isel.repositoryjdbi

import org.jdbi.v3.core.Jdbi
import org.jdbi.v3.core.kotlin.KotlinPlugin
import org.jdbi.v3.postgres.PostgresPlugin
import pt.isel.domain.*
import pt.isel.domain.game.GameHand
import pt.isel.domain.game.Match
import pt.isel.domain.game.Round
import pt.isel.repositoryjdbi.mappers.*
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
