package pt.isel.repository

interface Transaction {
    val repoUsers: RepositoryUser
    val repoLobbies: RepositoryLobby
    val repoMatches: RepositoryMatch
    val repoInvites: RepositoryInvite
    val repoRounds: RepositoryRound
    val repoGameHands: RepositoryGameHand

    fun rollback()
}
