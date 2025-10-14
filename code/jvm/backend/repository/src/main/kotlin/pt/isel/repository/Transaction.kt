package pt.isel.repository

interface Transaction {
    val repoUsers: RepositoryUser
    val repoLobbies: RepositoryLobby
    val repoInvites: RepositoryInvite

    fun rollback()
}
