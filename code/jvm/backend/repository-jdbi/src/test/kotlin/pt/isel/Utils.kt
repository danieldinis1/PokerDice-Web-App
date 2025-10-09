package pt.isel

import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.Jdbi
import org.postgresql.ds.PGSimpleDataSource

fun clearDatabase(jdbi: Jdbi) {
    jdbi.useHandle<Exception> { handle ->
        handle.execute("DELETE FROM dbo.TOKENS")
        handle.execute("DELETE FROM dbo.USERS")
        handle.execute("DELETE FROM dbo.LOBBIES")
        handle.execute("DELETE FROM dbo.LOBBY_PLAYERS")
        handle.execute("DELETE FROM dbo.LOBBY_INVITES")
        handle.execute("DELETE FROM dbo.MATCHS")
        handle.execute("DELETE FROM dbo.ROUNDS")

        // Reset identity columns
        handle.execute("ALTER SEQUENCE dbo.users_id_seq RESTART WITH 1")
        handle.execute("ALTER SEQUENCE dbo.lobbies_id_seq RESTART WITH 1")
        handle.execute("ALTER SEQUENCE dbo.matchs_id_seq RESTART WITH 1")
        handle.execute("ALTER SEQUENCE dbo.lobby_invites_id_seq RESTART WITH 1")
    }
}

val jdbi: Jdbi = Jdbi.create(
    PGSimpleDataSource().apply {
        setURL("jdbc:postgresql://localhost:5432/postgres")
        user = System.getProperty("DB_USER") ?: "postgres"
        password = System.getProperty("DB_PASSWORD") ?: "password"
    }
)

fun runWithHandle(block: (Handle) -> Unit) = jdbi.useTransaction<Exception>(block)