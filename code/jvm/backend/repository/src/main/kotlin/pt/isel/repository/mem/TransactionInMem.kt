package pt.isel.repository.mem

import pt.isel.repository.RepositoryGameHand
import pt.isel.repository.RepositoryInvite
import pt.isel.repository.RepositoryLobby
import pt.isel.repository.RepositoryMatch
import pt.isel.repository.RepositoryRound
import pt.isel.repository.RepositoryUser
import pt.isel.repository.Transaction

class TransactionInMem(
    override val repoUsers: RepositoryUser,
    override val repoLobbies: RepositoryLobby,
    override val repoMatches: RepositoryMatch,
    override val repoInvites: RepositoryInvite,
    override val repoRounds: RepositoryRound,
    override val repoGameHands: RepositoryGameHand,
) : Transaction {
    override fun rollback(): Unit = throw UnsupportedOperationException()
}
