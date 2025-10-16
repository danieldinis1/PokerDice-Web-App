package pt.isel.repository.mem

import pt.isel.repository.Transaction
import pt.isel.repository.TransactionManager

class TransactionManagerInMem : TransactionManager {
    private val repoUsers = RepositoryUserInMem()
    private val repoLobbies = RepositoryLobbyInMem()
    private val repoMatches = RepositoryMatchInMem()
    private val repoInvites = RepositoryInviteInMem()
    private val repoRounds = RepositoryRoundInMem()
    private val repoGameHands = RepositoryGameHandInMem()

    override fun <R> run(block: Transaction.() -> R): R = block(TransactionInMem(repoUsers, repoLobbies, repoMatches, repoInvites, repoRounds, repoGameHands))
}