package pt.isel.services

import org.mockito.Mockito
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import pt.isel.domain.Sha256TokenEncoder
import pt.isel.domain.UsersDomainConfig
import pt.isel.repository.mem.RepositoryGameHandInMem
import pt.isel.repository.mem.RepositoryInviteInMem
import pt.isel.repository.mem.RepositoryLobbyInMem
import pt.isel.repository.mem.RepositoryMatchInMem
import pt.isel.repository.mem.RepositoryRoundInMem
import pt.isel.repository.mem.RepositoryUserInMem
import pt.isel.repository.mem.TransactionManagerInMem
import java.time.Clock
import java.time.Duration

@Configuration
@ComponentScan("pt.isel.services", "pt.isel.repository")
class TestConfig {
    @Bean
    fun passwordEncoder() = BCryptPasswordEncoder()

    @Bean
    fun tokenEncoder() = Sha256TokenEncoder()

    @Bean
    fun clock(): Clock = Clock.systemUTC()

    @Bean
    fun repoUsers() = RepositoryUserInMem()

    @Bean
    fun repoLobbies(repoUsers: RepositoryUserInMem) = RepositoryLobbyInMem(repoUsers)

    @Bean
    fun repoMatches(repoUsers: RepositoryUserInMem) = RepositoryMatchInMem(repoUsers)

    @Bean
    fun repoRounds() = RepositoryRoundInMem()

    @Bean
    fun repoInvites() = RepositoryInviteInMem()

    @Bean
    fun repoGameHands() = RepositoryGameHandInMem()

    @Bean
    fun trxManager(
        repoUsers: RepositoryUserInMem,
        repoLobbies: RepositoryLobbyInMem,
        repoMatches: RepositoryMatchInMem,
        repoInvites: RepositoryInviteInMem,
        repoRounds: RepositoryRoundInMem,
        repoGameHands: RepositoryGameHandInMem,
    ) = TransactionManagerInMem(
        repoUsers,
        repoLobbies,
        repoMatches,
        repoInvites,
        repoRounds,
        repoGameHands,
    )

    @Bean
    fun matchEventManager(): MatchEventManager {
        return Mockito.mock(MatchEventManager::class.java)
    }

    @Bean
    fun lobbyEventManager(): LobbyEventManager {
        return Mockito.mock(LobbyEventManager::class.java)
    }

    @Bean
    fun matchService(
        trxManager: TransactionManagerInMem,
        eventManager: MatchEventManager,
    ) = MatchService(trxManager, eventManager)

    @Bean
    fun handsService(
        trxManager: TransactionManagerInMem,
        eventManager: MatchEventManager,
        lobbyEventManager: LobbyEventManager,
    ) = HandsService(trxManager, eventManager, lobbyEventManager)

    @Bean
    fun lobbyService(
        trxManager: TransactionManagerInMem,
        matchService: MatchService,
        lobbyEventManager: LobbyEventManager,
    ) = LobbyService(trxManager, matchService, lobbyEventManager)

    @Bean
    fun userAuthService(
        passwordEncoder: PasswordEncoder,
        trxManager: TransactionManagerInMem,
    ) = UserAuthService(
        passwordEncoder = passwordEncoder,
        tokenEncoder = tokenEncoder(),
        config = usersDomainConfig(),
        trxManager = trxManager,
        clock = clock(),
        inviteService = InviteService(trxManager),
    )

    @Bean
    fun usersDomainConfig() =
        UsersDomainConfig(
            tokenSize = 32,
            tokenExpire = Duration.ofHours(24),
            tokenRollingExpire = Duration.ofHours(2),
            maxTokensPerUser = 2,
            minPasswordLength = 5,
        )
}
