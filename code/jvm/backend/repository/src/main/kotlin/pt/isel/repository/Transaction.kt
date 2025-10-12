package pt.isel.repository

interface Transaction {
    val repoUsers: RepositoryUser
    val repoLobbies: RepositoryLobby

    fun rollback()
}
