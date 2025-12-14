package pt.isel

import org.mockito.Mockito
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.web.method.support.HandlerMethodArgumentResolver
import org.springframework.web.servlet.config.annotation.InterceptorRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import pt.isel.domain.Sha256TokenEncoder
import pt.isel.domain.TokenEncoder
import pt.isel.domain.UsersDomainConfig
import pt.isel.http.AuthenticatedUserArgumentResolver
import pt.isel.http.AuthenticationInterceptor
import pt.isel.http.UserController
import pt.isel.repository.TransactionManager
import pt.isel.repository.mem.RepositoryGameHandInMem
import pt.isel.repository.mem.RepositoryInviteInMem
import pt.isel.repository.mem.RepositoryLobbyInMem
import pt.isel.repository.mem.RepositoryMatchInMem
import pt.isel.repository.mem.RepositoryRoundInMem
import pt.isel.repository.mem.RepositoryUserInMem
import pt.isel.repository.mem.TransactionManagerInMem
import pt.isel.services.HandsService
import pt.isel.services.InviteService
import pt.isel.services.LobbyEventManager
import pt.isel.services.LobbyService
import pt.isel.services.MatchEventManager
import pt.isel.services.MatchService
import pt.isel.services.UserAuthService
import java.time.Clock
import java.time.Duration

@SpringBootApplication(scanBasePackageClasses = [UserController::class])
class TestConfig {
    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun tokenEncoder(): TokenEncoder = Sha256TokenEncoder()

    @Bean
    fun clock(): Clock = Clock.systemUTC()

    @Bean
    fun usersDomainConfig() =
        UsersDomainConfig(
            tokenSize = 256 / 8,
            tokenExpire = Duration.ofHours(24),
            tokenRollingExpire = Duration.ofHours(1),
            maxTokensPerUser = 3,
            minPasswordLength = 4,
        )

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
    fun transactionManager(
        repoUsers: RepositoryUserInMem,
        repoLobbies: RepositoryLobbyInMem,
        repoMatches: RepositoryMatchInMem,
        repoInvites: RepositoryInviteInMem,
        repoRounds: RepositoryRoundInMem,
        repoGameHands: RepositoryGameHandInMem,
    ): TransactionManager =
        TransactionManagerInMem(
            repoUsers,
            repoLobbies,
            repoMatches,
            repoInvites,
            repoRounds,
            repoGameHands,
        )

    @Bean
    fun matchEventManager(): MatchEventManager = Mockito.mock(MatchEventManager::class.java)

    @Bean
    fun lobbyEventManager(): LobbyEventManager = Mockito.mock(LobbyEventManager::class.java)

    @Bean
    fun matchService(
        transactionManager: TransactionManager,
        matchEventManager: MatchEventManager,
    ) = MatchService(
        trxManager = transactionManager,
        eventManager = matchEventManager,
    )

    @Bean
    fun handsService(
        transactionManager: TransactionManager,
        matchEventManager: MatchEventManager,
        lobbyEventManager: LobbyEventManager,
    ) = HandsService(
        trxManager = transactionManager,
        eventManager = matchEventManager,
        lobbyEventManager = lobbyEventManager,
    )

    @Bean
    fun lobbyService(
        transactionManager: TransactionManager,
        matchService: MatchService,
        lobbyEventManager: LobbyEventManager,
    ) = LobbyService(
        trxManager = transactionManager,
        matchService = matchService,
        lobbyEventManager = lobbyEventManager,
    )

    @Bean
    fun inviteService(transactionManager: TransactionManager) = InviteService(transactionManager)

    @Bean
    fun userAuthService(
        passwordEncoder: PasswordEncoder,
        tokenEncoder: TokenEncoder,
        usersDomainConfig: UsersDomainConfig,
        transactionManager: TransactionManager,
        clock: Clock,
        inviteService: InviteService,
    ) = UserAuthService(
        passwordEncoder = passwordEncoder,
        tokenEncoder = tokenEncoder,
        config = usersDomainConfig,
        trxManager = transactionManager,
        clock = clock,
        inviteService = inviteService,
    )
}

@Configuration
class TestWebConfig(
    private val authenticationInterceptor: AuthenticationInterceptor,
    private val authenticatedUserArgumentResolver: AuthenticatedUserArgumentResolver,
) : WebMvcConfigurer {
    override fun addInterceptors(registry: InterceptorRegistry) {
        registry.addInterceptor(authenticationInterceptor)
    }

    override fun addArgumentResolvers(resolvers: MutableList<HandlerMethodArgumentResolver>) {
        resolvers.add(authenticatedUserArgumentResolver)
    }
}
