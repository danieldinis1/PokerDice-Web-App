package pt.isel.http

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import pt.isel.domain.Sha256TokenEncoder
import pt.isel.domain.UsersDomainConfig
import pt.isel.repository.TransactionManager
import java.time.Clock
import java.time.Duration

@Configuration
@ComponentScan("pt.isel.http")
class TestConfig {
    @Bean
    fun passwordEncoder() = BCryptPasswordEncoder()

    @Bean
    fun tokenEncoder() = Sha256TokenEncoder()

    @Bean
    fun clock(): Clock = Clock.systemUTC()

    @Bean
    fun trxManager() = TransactionManager()

    @Bean
    fun usersDomainConfig() =
        UsersDomainConfig(
            tokenSize = 256 / 8,
            tokenExpire = Duration.ofHours(24),
            tokenRollingExpire = Duration.ofHours(1),
            maxTokensPerUser = 3,
            minPasswordLength = 4
        )
}