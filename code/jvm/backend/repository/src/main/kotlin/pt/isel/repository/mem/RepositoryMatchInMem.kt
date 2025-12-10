package pt.isel.repository.mem

import pt.isel.domain.PlayerInfoModel
import pt.isel.domain.User
import pt.isel.domain.game.Match
import pt.isel.domain.game.Player
import pt.isel.repository.RepositoryMatch
import pt.isel.repository.RepositoryUser
import java.util.concurrent.atomic.AtomicInteger

class RepositoryMatchInMem(private val userRepo: RepositoryUser) : RepositoryMatch {
    private val matches = mutableMapOf<Int, Match>()
    private val idGenerator = AtomicInteger(1)

    override fun createMatch(
        lobbyId: Int,
        currentRound: Int,
        maxRounds: Int,
    ): Int {
        val id = idGenerator.getAndIncrement()
        val match =
            Match(
                id = id,
                lobbyId = lobbyId,
                currentRound = currentRound,
                maxRounds = maxRounds,
                players = mutableListOf(),
            )
        matches[id] = match
        return id
    }

    override fun addPlayerToMatch(
        matchId: Int,
        playerId: Int,
    ) {
        val match = matches[matchId]
        if (match == null) {
            throw IllegalStateException("Match with ID $matchId does not exist.")
        }

        val user: User =
            userRepo.findById(playerId)
                ?: throw IllegalArgumentException("User with ID $playerId does not exist.")

        val newPlayer = Player(user, bet = 0, isHost = false)
        val updatedPlayers = match.players.toMutableList().apply { add(newPlayer) }
        val updated = match.copy(players = updatedPlayers)
        matches[matchId] = updated
    }

    override fun incrementCurrentRound(matchId: Int) {
        val match = matches[matchId]
        if (match != null) {
            val updated = match.copy(currentRound = match.currentRound + 1)
            matches[matchId] = updated
        }
    }

    override fun setWinner(
        matchId: Int,
        winnerId: Int,
    ) {
        // No-op: Winner is determined dynamically by querying
        // RepositoryRound.getPlayerWithMostCoinsWon(matchId)
        // Nothing needs to be stored in the Match object
    }

    override fun countMatchesByPlayerId(playerId: Int): Int {
        return matches.values.count { match ->
            match.players.any { player -> player.player.id == playerId }
        }
    }

    override fun getPlayersInMatchInfo(
        matchId: Int,
        roundId: Int,
    ): List<PlayerInfoModel> {
        return emptyList()
    }

    override fun findById(id: Int): Match? = matches[id]

    override fun findAll(): List<Match> = matches.values.toList()

    override fun save(entity: Match) {
        matches[entity.id] = entity
    }

    override fun deleteById(id: Int) {
        matches.remove(id)
    }

    override fun clear() {
        matches.clear()
        idGenerator.set(1)
    }
}
