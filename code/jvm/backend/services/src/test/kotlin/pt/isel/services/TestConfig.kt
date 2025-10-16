package pt.isel.services

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import pt.isel.domain.Sha256TokenEncoder
import pt.isel.domain.UsersDomainConfig
import pt.isel.repository.RepositoryUser
import pt.isel.repository.mem.RepositoryUserInMem
import pt.isel.repository.mem.TransactionManagerInMem
import java.time.Clock
import java.time.Duration

@Configuration
@ComponentScan("pt.isel")
class TestConfig {
    @Bean
    fun passwordEncoder() = BCryptPasswordEncoder()

    @Bean
    fun tokenEncoder() = Sha256TokenEncoder()

    @Bean
    fun clock(): Clock = Clock.systemUTC()

    @Bean
    fun trxManager() = TransactionManagerInMem()

    @Bean
    fun repositoryUser(): RepositoryUser = RepositoryUserInMem()

    @Bean
    fun userAuthService(
        repositoryUser: RepositoryUser,
        passwordEncoder: PasswordEncoder,
    ): UserAuthService =
        UserAuthService(
            passwordEncoder = passwordEncoder,
            tokenEncoder = tokenEncoder(),
            config = usersDomainConfig(),
            trxManager = trxManager(),
            clock = clock(),
            inviteService = InviteService(trxManager()),
        )

    @Bean
    fun usersDomainConfig() =
        UsersDomainConfig(
            tokenSize = 32,
            tokenExpire = Duration.ofHours(1),
            tokenRollingExpire = Duration.ofMinutes(10),
            maxTokensPerUser = 5,
            minPasswordLength = 5,
        )
}
