package pt.isel.repositoryjdbi

import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.kotlin.mapTo
import org.slf4j.LoggerFactory
import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.Token
import pt.isel.domain.TokenValidationInformation
import pt.isel.domain.User
import pt.isel.repository.RepositoryUser
import pt.isel.repositoryjdbi.mappers.UserAndTokenMapper
import pt.isel.repositoryjdbi.mappers.UserMapper
import java.time.Instant

class RepositoryUserJdbi(private val handle: Handle) : RepositoryUser {
    override fun findById(id: Int): User? =
        handle.createQuery("SELECT * FROM dbo.users WHERE id = :id")
            .bind("id", id).map(UserMapper())
            .findOne().orElse(null)

    override fun findAll(): List<User> =
        handle.createQuery("SELECT * FROM dbo.USERS")
            .map(UserMapper())
            .list()

    override fun save(entity: User) {
        handle
            .createUpdate(
                """
            UPDATE dbo.users 
            SET username = :username, balance = :balance, totalBets_placed = :totalBetsPlaced 
            WHERE id = :id
            """,
            ).bind("username", entity.username)
            .bind("balance", entity.balance)
            .bind("totalBetsPlaced", entity.totalBetsPlaced)
            .bind("id", entity.id)
            .execute()
    }

    override fun deleteById(id: Int) {
        handle
            .createUpdate("DELETE FROM dbo.users WHERE id = :id")
            .bind("id", id)
            .execute()
    }

    override fun clear() {
        handle.createUpdate("DELETE FROM dbo.Tokens").execute()
        handle.createUpdate("DELETE FROM dbo.users").execute()
    }

    override fun getUserByUsername(username: String): User? =
        handle.createQuery("SELECT * FROM dbo.users WHERE username = :username")
            .bind("username", username).map(UserMapper())
            .findOne().orElse(null)

    override fun createUser(
        name: String,
        passwordValidation: PasswordValidationInformation,
    ): User {
        val id =
            handle.createUpdate("INSERT INTO dbo.users (username, password) VALUES (:username,:password)")
                .bind("username", name)
                .bind("password", passwordValidation.validationInfo)
                .executeAndReturnGeneratedKeys().mapTo(Int::class.java)
                .one()
        return User(id, name, passwordValidation, 0, 0)
    }

    override fun getTokenByValidationInfo(tokenValidationInfo: TokenValidationInformation): Pair<User, Token>? =
        handle
            .createQuery(
                """
                select users.id, users.username, users.password, users.balance, users.totalBets_placed, tokens.token_validation, tokens.created_at, tokens.last_used_at
                from dbo.Users as users 
                inner join dbo.Tokens as tokens 
                on users.id = tokens.user_id
                where tokens.token_validation = :validation_information
            """,
            ).bind("validation_information", tokenValidationInfo.validationInfo)
            .map(UserAndTokenMapper())
            .singleOrNull()
            ?.userAndToken

    override fun createToken(
        token: Token,
        maxTokens: Int,
    ) {
        handle
            .createUpdate(
                """
                insert into dbo.Tokens(user_id, token_validation, created_at, last_used_at) 
                values (:user_id, :token_validation, :created_at, :last_used_at)
                """.trimIndent(),
            ).bind("user_id", token.userId)
            .bind("token_validation", token.tokenValidation.validationInfo)
            .bind("created_at", java.sql.Timestamp.from(token.createdAt))
            .bind("last_used_at", java.sql.Timestamp.from(token.lastUsedAt))
            .execute()
    }

    override fun updateTokenLastUsed(
        token: Token,
        now: Instant,
    ): Int =
        handle
            .createUpdate(
                """
                update dbo.Tokens
                set last_used_at = :last_used_at
                where token_validation = :validation_information
                """.trimIndent(),
            ).bind("last_used_at", java.sql.Timestamp.from(now))
            .bind("validation_information", token.tokenValidation.validationInfo)
            .execute()

    override fun awardWinnings(
        userId: Int,
        noPlayers: Int,
        bet: Int,
    ) {
        handle.createUpdate(
            """
            update dbo.users
            set balance = balance + :noPlayers
            where id = :userId
            """.trimIndent(),
        )
            .bind("noPlayers", noPlayers * bet)
            .bind("userId", userId)
            .execute()
    }

    override fun removeTokenByValidationInfo(tokenValidationInfo: TokenValidationInformation): Int =
        handle
            .createUpdate(
                """
                delete from dbo.Tokens
                where token_validation = :validation_information
            """,
            ).bind("validation_information", tokenValidationInfo.validationInfo)
            .execute()

    override fun deductBalanceAndIncrementBets(
        userId: Int,
        amount: Int,
    ) {
        handle
            .createUpdate(
                """
                UPDATE dbo.users 
                SET balance = balance - :amount, totalBets_placed = totalBets_placed + :amount
                WHERE id = :userId
                """,
            ).bind("userId", userId)
            .bind("amount", amount)
            .execute()
    }

    companion object {
        private val logger = LoggerFactory.getLogger(RepositoryUserJdbi::class.java)
    }
}
