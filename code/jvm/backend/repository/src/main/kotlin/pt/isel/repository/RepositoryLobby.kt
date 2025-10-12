package pt.isel.repository

import pt.isel.domain.Lobby

interface RepositoryLobby : Repository<Lobby> {
    fun createLobby(
        hostId: Int,
        description: String,
        numberRounds: Int,
        maxPlayers: Int,
    ): Lobby
}
