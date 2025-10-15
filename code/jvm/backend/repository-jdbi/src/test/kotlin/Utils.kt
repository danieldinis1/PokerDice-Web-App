package pt.isel.repositoryjdbi.test

import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.Jdbi
import org.postgresql.ds.PGSimpleDataSource
import pt.isel.repositoryjdbi.Environment
import pt.isel.repositoryjdbi.TransactionManagerJdbi
import pt.isel.repositoryjdbi.configureWithAppRequirements

fun clearDatabase(jdbi: Jdbi) {
    jdbi.useHandle<Exception> { handle ->
        handle.execute("TRUNCATE TABLE dbo.HANDS CASCADE")
        handle.execute("TRUNCATE TABLE dbo.INVITES CASCADE")
        handle.execute("TRUNCATE TABLE dbo.ROUNDS CASCADE")
        handle.execute("TRUNCATE TABLE dbo.MATCHES CASCADE")
        handle.execute("TRUNCATE TABLE dbo.LOBBY_PLAYERS CASCADE")
        handle.execute("TRUNCATE TABLE dbo.LOBBIES CASCADE")
        handle.execute("TRUNCATE TABLE dbo.TOKENS CASCADE")
        handle.execute("TRUNCATE TABLE dbo.USERS CASCADE")
    }
}

val jdbi =
    Jdbi
        .create(
            PGSimpleDataSource().apply {
                setURL(Environment.getDbUrl())
                user = Environment.getDbUser() // Nome de usuário do banco de dados
                password = Environment.getDbPassword() // Senha do banco de dados
            },
        ).configureWithAppRequirements()

val transactionManager = TransactionManagerJdbi(jdbi)

fun runWithHandle(block: (Handle) -> Unit) = jdbi.useTransaction<Exception>(block)
