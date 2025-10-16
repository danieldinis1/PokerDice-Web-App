package pt.isel.repository.mem

import pt.isel.domain.User
import pt.isel.domain.game.Match
import pt.isel.domain.game.Player
import pt.isel.repository.RepositoryMatch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.collections.get
import kotlin.text.set

class RepositoryMatchInMem : RepositoryMatch {
    private val matches = mutableMapOf<Int, Match>()
    private val idGenerator = AtomicInteger(1)
    private val players = mutableListOf<Player>()
    private val userRepo = RepositoryUserInMem()

    override fun createMatch(lobbyId: Int, currentRound: Int, maxRounds: Int): Int {
        val id = idGenerator.getAndIncrement()
        val match = Match(
            id = id,
            lobbyId = lobbyId,
            currentRound = currentRound,
            maxRounds = maxRounds,
            players = players,
        )
        matches[id] = match
        return id
    }

    override fun addPlayerToMatch(matchId: Int, playerId: Int) {
        val match = matches[matchId]
        if (match != null) {
            val user: User = userRepo.findById(playerId)!!
            val newPlayer = Player(user, bet = 0, isHost = false)
            val updated = match.copy(players = match.players + newPlayer)
            matches[matchId] = updated
        }
    }

    override fun incrementCurrentRound(matchId: Int) {
        val match = matches[matchId]
        if (match != null) {
            val updated = match.copy(currentRound = match.currentRound + 1)
            matches[matchId] = updated
        }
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
    }
}
