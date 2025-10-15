package pt.isel.repositoryjdbi

import org.jdbi.v3.core.Handle
import pt.isel.repository.Transaction

class TransactionJdbi(
    private val handle: Handle,
) : Transaction {
    override val repoUsers = RepositoryUserJdbi(handle)
    override val repoLobbies = RepositoryLobbyJdbi(handle)
    override val repoMatches = RepositoryMatchJdbi(handle)
    override val repoInvites = RepositoryInviteJdbi(handle)
    override val repoRounds = RepositoryRoundJdbi(handle)
    override val repoGameHands = RepositoryGameHandJdbi(handle)

    override fun rollback() {
        handle.rollback()
    }
}
