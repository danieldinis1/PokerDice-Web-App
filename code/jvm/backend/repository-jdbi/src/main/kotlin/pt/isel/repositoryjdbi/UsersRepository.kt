package pt.isel.repositoryjdbi

import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.kotlin.mapTo
import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.Token
import pt.isel.domain.TokenValidationInformation
import pt.isel.domain.User
import pt.isel.repository.RepositoryUser
import pt.isel.repositoryjdbi.mappers.UserMapper
import java.time.Instant

class UsersRepository(private val handle: Handle) : RepositoryUser {
    override fun findById(userId: Int): User? =
        handle.createQuery("SELECT * FROM dbo.users WHERE id = :id")
            .bind("id", userId).map(UserMapper())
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
            SET name = :name, email = :email 
            WHERE id = :id
            """,
            ).bindBean(entity)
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
        username: String,
        passwordValidationInfo: PasswordValidationInformation,
    ): User {
        val id =
            handle.createUpdate("INSERT INTO dbo.users (username, password) VALUES (:username,:password)")
                .bind("username", username)
                .bind("password", passwordValidationInfo.validationInfo)
                .executeAndReturnGeneratedKeys().mapTo(Int::class.java)
                .one()
        return User(id, username, passwordValidationInfo, 0)
    }

    override fun getTokenByValidationInfo(tokenValidationInfo: TokenValidationInformation): Pair<User, Token>? =
        handle.createQuery(
            """
                SELECT id, username,password, token,created_at,last_used_at 
                from dbo.USERS as users 
                inner join dbo.TOKENS as tokens 
                on users.id = tokens.user_id 
                where  token = :validation_info
            """.trimMargin(),
        )
            .bind("validation_info", tokenValidationInfo)
            .mapTo<UserAndTokenModel>()
            .singleOrNull()
            ?.userAndToken

    override fun createToken(
        token: Token,
        maxTokens: Int,
    ) {
        val deletions =
            handle
                .createUpdate(
                    """
                    delete from dbo.Tokens 
                    where user_id = :user_id 
                        and token_validation in (
                            select token_validation from dbo.Tokens where user_id = :user_id 
                                order by last_used_at desc offset :offset
                        )
                    """.trimIndent(),
                ).bind("user_id", token.userId)
                .bind("offset", maxTokens - 1)
                .execute()

        handle
            .createUpdate(
                """
                insert into dbo.Tokens(user_id, token_validation, created_at, last_used_at) 
                values (:user_id, :token_validation, :created_at, :last_used_at)
                """.trimIndent(),
            ).bind("user_id", token.userId)
            .bind("token_validation", token.tokenValidation.validationInfo)
            .bind("created_at", token.createdAt)
            .bind("last_used_at", token.lastUsedAt)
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
            ).bind("last_used_at", now.epochSecond)
            .bind("validation_information", token.tokenValidation.validationInfo)
            .execute()

    override fun removeTokenByValidationInfo(tokenValidationInfo: TokenValidationInformation): Int =
        handle
            .createUpdate(
                """
                delete from dbo.Tokens
                where token_validation = :validation_information
            """,
            ).bind("validation_information", tokenValidationInfo.validationInfo)
            .execute()
}
