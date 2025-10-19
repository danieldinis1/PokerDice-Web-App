package pt.isel.repositoryjdbi.test.pt.isel.jdbi

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.TestInstance
import pt.isel.domain.PasswordValidationInformation
import pt.isel.repositoryjdbi.RepositoryLobbyJdbi
import pt.isel.repositoryjdbi.RepositoryUserJdbi
import pt.isel.repositoryjdbi.test.clearDatabase
import pt.isel.repositoryjdbi.test.jdbi
import pt.isel.repositoryjdbi.test.runWithHandle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RepositoryLobbyJdbiTests {
    @BeforeEach
    fun clearTables() {
        clearDatabase(jdbi)
    }

    @Test
    fun `createLobby e findById devem funcionar corretamente`() {
        runWithHandle { handle ->
            val userRepo = RepositoryUserJdbi(handle)
            val user = userRepo.createUser("host1", PasswordValidationInformation("pw"))
            val repo = RepositoryLobbyJdbi(handle)
            val created = repo.createLobby(user.id, "desc", 3, 4)
            val fetched = repo.findById(created.id)
            assertNotNull(fetched)
            assertEquals("desc", fetched.description)
            assertEquals(user.id, fetched.hostId)
            assertEquals(1, fetched.numberOfPlayers)
        }
    }

    @Test
    fun `findAll deve retornar todos os lobbies`() {
        runWithHandle { handle ->
            val userRepo = RepositoryUserJdbi(handle)
            val user1 = userRepo.createUser("host1", PasswordValidationInformation("pw"))
            val user2 = userRepo.createUser("host2", PasswordValidationInformation("pw"))
            val repo = RepositoryLobbyJdbi(handle)
            repo.createLobby(user1.id, "lobby1", 3, 4)
            repo.createLobby(user2.id, "lobby2", 5, 6)
            val all = repo.findAll()
            assertEquals(2, all.size)
            assertTrue(all.any { it.description == "lobby1" })
            assertTrue(all.any { it.description == "lobby2" })
        }
    }

    @Test
    fun `save deve atualizar lobby`() {
        runWithHandle { handle ->
            val userRepo = RepositoryUserJdbi(handle)
            val user = userRepo.createUser("host1", PasswordValidationInformation("pw"))
            val repo = RepositoryLobbyJdbi(handle)
            val lobby = repo.createLobby(user.id, "desc", 3, 4)
            val updated = lobby.copy(description = "nova desc", maxPlayers = 10)
            repo.save(updated)
            val found = repo.findById(lobby.id)
            assertEquals("nova desc", found?.description)
            assertEquals(10, found?.maxPlayers)
        }
    }

    @Test
    fun `deleteById deve remover lobby`() {
        runWithHandle { handle ->
            val userRepo = RepositoryUserJdbi(handle)
            val user = userRepo.createUser("host1", PasswordValidationInformation("pw"))
            val repo = RepositoryLobbyJdbi(handle)
            val lobby = repo.createLobby(user.id, "desc", 3, 4)
            repo.deleteById(lobby.id)
            assertNull(repo.findById(lobby.id))
        }
    }

    @Test
    fun `clear deve remover todos os lobbies`() {
        runWithHandle { handle ->
            val userRepo = RepositoryUserJdbi(handle)
            val user = userRepo.createUser("host1", PasswordValidationInformation("pw"))
            val repo = RepositoryLobbyJdbi(handle)
            repo.createLobby(user.id, "desc", 3, 4)
            repo.clear()
            assertTrue(repo.findAll().isEmpty())
        }
    }

    @Test
    fun `joinLobby e leaveLobby devem adicionar e remover jogador corretamente`() {
        runWithHandle { handle ->
            val userRepo = RepositoryUserJdbi(handle)
            val host = userRepo.createUser("host", PasswordValidationInformation("pw"))
            val player = userRepo.createUser("player", PasswordValidationInformation("pw"))
            val repo = RepositoryLobbyJdbi(handle)
            val lobby = repo.createLobby(host.id, "desc", 3, 4)
            val joined = repo.joinLobby(lobby.id, player.id)
            assertTrue(joined)
            assertTrue(repo.isPlayerInLobby(lobby.id, player.id))
            val left = repo.leaveLobby(lobby.id, player.id)
            assertTrue(left)
            assertFalse(repo.isPlayerInLobby(lobby.id, player.id))
        }
    }

    @Test
    fun `getLobbyPlayerCount deve retornar o numero correto de jogadores`() {
        runWithHandle { handle ->
            val userRepo = RepositoryUserJdbi(handle)
            val host = userRepo.createUser("host", PasswordValidationInformation("pw"))
            val player2 = userRepo.createUser("player2", PasswordValidationInformation("pw"))
            val player3 = userRepo.createUser("player3", PasswordValidationInformation("pw"))
            val repo = RepositoryLobbyJdbi(handle)
            val lobby = repo.createLobby(host.id, "desc", 3, 4)
            repo.joinLobby(lobby.id, player2.id)
            repo.joinLobby(lobby.id, player3.id)
            val count = repo.getLobbyPlayerCount(lobby.id)
            assertEquals(3, count) // host + 2 jogadores
        }
    }

    @Test
    fun `isPlayerHost deve identificar corretamente o host`() {
        runWithHandle { handle ->
            val userRepo = RepositoryUserJdbi(handle)
            val host = userRepo.createUser("host10", PasswordValidationInformation("pw"))
            val player = userRepo.createUser("player20", PasswordValidationInformation("pw"))
            val repo = RepositoryLobbyJdbi(handle)
            val lobby = repo.createLobby(host.id, "desc", 3, 4)
            assertTrue(repo.isPlayerHost(lobby.id, host.id))
            repo.joinLobby(lobby.id, player.id)
            assertFalse(repo.isPlayerHost(lobby.id, player.id))
        }
    }

    @Test
    fun `startLobby deve atualizar o estado do lobby`() {
        runWithHandle { handle ->
            val userRepo = RepositoryUserJdbi(handle)
            val user = userRepo.createUser("host1", PasswordValidationInformation("pw"))
            val repo = RepositoryLobbyJdbi(handle)
            val lobby = repo.createLobby(user.id, "desc", 3, 4)
            val started = repo.startLobby(lobby.id)
            assertTrue(started)
            val found = repo.findById(lobby.id)
            assertEquals(true, found?.isStarted)
        }
    }
}
