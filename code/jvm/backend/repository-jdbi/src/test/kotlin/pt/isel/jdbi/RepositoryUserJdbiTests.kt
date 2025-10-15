import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.TestInstance
import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.Token
import pt.isel.domain.TokenValidationInformation
import pt.isel.repositoryjdbi.RepositoryUserJdbi
import pt.isel.repositoryjdbi.test.clearDatabase
import pt.isel.repositoryjdbi.test.jdbi
import pt.isel.repositoryjdbi.test.runWithHandle
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RepositoryUserJdbiTests {
    @BeforeEach
    fun clearTables() {
        clearDatabase(jdbi)
    }

    @Test
    fun `createUser and findById should insert and retrieve correctly`() {
        runWithHandle { handle ->
            val repo = RepositoryUserJdbi(handle)
            val created = repo.createUser("alice", PasswordValidationInformation("hashed123"))

            val fetched = repo.findById(created.id)
            assertNotNull(fetched)
            assertEquals("alice", fetched.username)
            assertEquals("hashed123", fetched.passwordValidationInfo.validationInfo)
        }
    }

    @Test
    fun `save should update user data`() {
        runWithHandle { handle ->
            val repo = RepositoryUserJdbi(handle)
            val user = repo.createUser("bob", PasswordValidationInformation("pw"))
            val updated = user.copy(username = "bobby", balance = 1000)
            repo.save(updated)

            val found = repo.findById(user.id)
            assertEquals("bobby", found?.username)
            assertEquals(1000, found?.balance)
        }
    }

    @Test
    fun `deleteById should remove a user`() {
        runWithHandle { handle ->
            val repo = RepositoryUserJdbi(handle)
            val user = repo.createUser("charlie", PasswordValidationInformation("pw"))

            repo.deleteById(user.id)
            assertNull(repo.findById(user.id))
        }
    }

    @Test
    fun `getUserByUsername should find correct user`() {
        runWithHandle { handle ->
            val repo = RepositoryUserJdbi(handle)
            repo.createUser("david", PasswordValidationInformation("pw"))

            val found = repo.getUserByUsername("david")
            assertNotNull(found)
            assertEquals("david", found.username)

            assertNull(repo.getUserByUsername("nonexistent"))
        }
    }

    @Test
    fun `findAll deve retornar todos os utilizadores`() {
        runWithHandle { handle ->
            val repo = RepositoryUserJdbi(handle)
            repo.createUser("user1", PasswordValidationInformation("pw1"))
            repo.createUser("user2", PasswordValidationInformation("pw2"))
            val all = repo.findAll()
            assertEquals(2, all.size)
            assertTrue(all.any { it.username == "user1" })
            assertTrue(all.any { it.username == "user2" })
        }
    }

    @Test
    fun `clear deve remover todos os utilizadores e tokens`() {
        runWithHandle { handle ->
            val repo = RepositoryUserJdbi(handle)
            repo.createUser("user", PasswordValidationInformation("pw"))
            repo.clear()
            assertTrue(repo.findAll().isEmpty())
        }
    }

    @Test
    fun `createToken e getTokenByValidationInfo devem funcionar corretamente`() {
        runWithHandle { handle ->
            val repo = RepositoryUserJdbi(handle)
            val user = repo.createUser("tokenuser", PasswordValidationInformation("pw"))
            val tokenValidation = TokenValidationInformation("token123")
            val now = Instant.now()
            val token = Token(user.id, tokenValidation, now, now)
            repo.createToken(token, maxTokens = 5)
            val result = repo.getTokenByValidationInfo(tokenValidation)
            assertNotNull(result)
            assertEquals(user.id, result.first.id)
            assertEquals(tokenValidation.validationInfo, result.second.tokenValidation.validationInfo)
        }
    }

    @Test
    fun `updateTokenLastUsed deve atualizar o campo last_used_at`() {
        runWithHandle { handle ->
            val repo = RepositoryUserJdbi(handle)
            val user = repo.createUser("updateuser", PasswordValidationInformation("pw"))
            val tokenValidation = TokenValidationInformation("token456")
            val now = Instant.now()
            val token = Token(user.id, tokenValidation, now, now)
            repo.createToken(token, maxTokens = 5)
            val newInstant = now.plusSeconds(60)
            val updatedRows = repo.updateTokenLastUsed(token, newInstant)
            assertEquals(1, updatedRows)
        }
    }

    @Test
    fun `removeTokenByValidationInfo deve remover o token correto`() {
        runWithHandle { handle ->
            val repo = RepositoryUserJdbi(handle)
            val user = repo.createUser("removeuser", PasswordValidationInformation("pw"))
            val tokenValidation = TokenValidationInformation("token789")
            val now = Instant.now()
            val token = Token(user.id, tokenValidation, now, now)
            repo.createToken(token, maxTokens = 5)
            val removed = repo.removeTokenByValidationInfo(tokenValidation)
            assertEquals(1, removed)
            val result = repo.getTokenByValidationInfo(tokenValidation)
            assertNull(result)
        }
    }
}
