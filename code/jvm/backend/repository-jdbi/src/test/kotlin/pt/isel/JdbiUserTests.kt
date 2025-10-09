package pt.isel

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import pt.isel.domain.PasswordValidationInformation
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class JdbiUserTests {

    @AfterEach
    fun tearDown() {
        clearDatabase(jdbi)
    }

    @Test
    fun `user created with success`() {
        runWithHandle { handle ->
            val repo = UsersRepository(handle)
            val user = repo.createUser("test-user", PasswordValidationInformation("hashed-pass"))
            assertNotNull(user)
            assertEquals("test-user", user.username)
            assertEquals(0, user.balance)
            assertEquals("hashed-pass", user.passwordValidationInfo.validationInfo)

        }
    }

}