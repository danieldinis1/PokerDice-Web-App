package pt.isel

import org.jdbi.v3.core.Jdbi
import org.postgresql.ds.PGSimpleDataSource
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.web.method.support.HandlerMethodArgumentResolver
import org.springframework.web.servlet.config.annotation.CorsRegistry
import org.springframework.web.servlet.config.annotation.InterceptorRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import pt.isel.domain.Sha256TokenEncoder
import pt.isel.domain.UsersDomainConfig
import pt.isel.http.AuthenticatedUserArgumentResolver
import pt.isel.http.AuthenticationInterceptor
import pt.isel.repositoryjdbi.TransactionManagerJdbi
import pt.isel.repositoryjdbi.configureWithAppRequirements
import pt.isel.services.InviteService
import pt.isel.services.UserAuthService
import java.time.Clock
import java.time.Duration

@Configuration
class PipelineConfigurer(
    val authenticationInterceptor: AuthenticationInterceptor,
    val authenticatedUserArgumentResolver: AuthenticatedUserArgumentResolver,
) : WebMvcConfigurer {
    override fun addInterceptors(registry: InterceptorRegistry) {
        registry.addInterceptor(authenticationInterceptor)
    }

    override fun addArgumentResolvers(resolvers: MutableList<HandlerMethodArgumentResolver>) {
        resolvers.add(authenticatedUserArgumentResolver)
    }

    override fun addCorsMappings(registry: CorsRegistry) {
        registry
            .addMapping("/**")
            .allowedOrigins(
                "http://localhost:5173",  // Vite dev server
                "http://localhost:4000"    // Nginx production
            )
            .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
            .allowedHeaders("*")
            .allowCredentials(true) // Importante para cookies!
            .maxAge(3600)
    }
}

@SpringBootApplication
class AppPokerDice {
    @Bean
    fun jdbi() =
        Jdbi
            .create(
                PGSimpleDataSource().apply {
                    setURL(Environment.getDbUrl())
                },
            ).configureWithAppRequirements()

    @Bean
    fun trxManagerJdbi(jdbi: Jdbi): TransactionManagerJdbi = TransactionManagerJdbi(jdbi)

    @Bean
    fun passwordEncoder() = BCryptPasswordEncoder()

    @Bean
    fun tokenEncoder() = Sha256TokenEncoder()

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
    fun inviteService() = InviteService(trxManagerJdbi(jdbi()))

    @Bean
    fun userAuthService() =
        UserAuthService(passwordEncoder(), tokenEncoder(), usersDomainConfig(), trxManagerJdbi(jdbi()), clock(), inviteService())
}

fun main(args: Array<String>) {
    runApplication<AppPokerDice>(*args)
}
