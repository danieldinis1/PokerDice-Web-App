package pt.isel.repositoryjdbi

import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.kotlin.mapTo
import pt.isel.domain.PlayerInfoModel
import pt.isel.domain.game.Match
import pt.isel.repository.RepositoryMatch

class RepositoryMatchJdbi(private val handle: Handle) : RepositoryMatch {
    override fun createMatch(
        lobbyId: Int,
        currentRound: Int,
        maxRounds: Int,
    ): Int {
        val id =
            handle.createUpdate(
                """
            INSERT INTO dbo.matches (lobbyId, current_round, max_rounds) 
            VALUES (:lobbyId, :currentRound, :maxRounds)
            """,
            )
                .bind("lobbyId", lobbyId)
                .bind("currentRound", currentRound)
                .bind("maxRounds", maxRounds)
                .executeAndReturnGeneratedKeys()
                .mapTo<Int>()
                .one()
        return id
    }

    override fun findById(id: Int): Match? =
        handle.createQuery("SELECT * FROM dbo.matches WHERE id = :id")
            .bind("id", id)
            .mapTo(Match::class.java)
            .singleOrNull()

    override fun findAll(): List<Match> =
        handle.createQuery("SELECT * FROM dbo.matches")
            .mapTo(Match::class.java)
            .list()

    override fun save(entity: Match) {
        handle.createUpdate(
            """
            UPDATE dbo.matches
            SET lobbyId = :lobbyId, current_round = :currentRound, 
                max_rounds = :maxRounds, winnerId = :winnerId
            WHERE id = :id
            """,
        ).bind("lobbyId", entity.lobbyId)
            .bind("currentRound", entity.currentRound)
            .bind("maxRounds", entity.maxRounds)
            .bind("winnerId", entity.winnerId)
            .bind("id", entity.id)
            .execute()
    }

    override fun deleteById(id: Int) {
        handle.createUpdate("DELETE FROM dbo.matches WHERE id = :id")
            .bind("id", id)
            .execute()
    }

    override fun clear() {
        handle.createUpdate("DELETE FROM dbo.matches").execute()
    }

    override fun addPlayerToMatch(
        matchId: Int,
        playerId: Int,
    ) {
        handle.createUpdate(
            "INSERT INTO dbo.match_players (matchId, playerId) VALUES (:matchId, :playerId)",
        ).bind("matchId", matchId)
            .bind("playerId", playerId)
            .execute()
    }

    override fun incrementCurrentRound(matchId: Int) {
        handle.createUpdate(
            """
            UPDATE dbo.matches 
            SET current_round = current_round + 1
            WHERE id = :matchId
            """,
        ).bind("matchId", matchId)
            .execute()
    }

    override fun setWinner(
        matchId: Int,
        winnerId: Int,
    ) {
        handle.createUpdate(
            """
            UPDATE dbo.matches 
            SET winnerId = :winnerId
            WHERE id = :matchId
            """,
        ).bind("matchId", matchId)
            .bind("winnerId", winnerId)
            .execute()
    }

    override fun countMatchesByPlayerId(playerId: Int): Int {
        return handle.createQuery(
            """
            SELECT COUNT(DISTINCT matchId) 
            FROM dbo.MATCH_PLAYERS 
            WHERE playerId = :playerId
            """,
        )
            .bind("playerId", playerId)
            .mapTo<Int>()
            .one()
    }

    override fun getPlayersInMatchInfo(
        matchId: Int,
        roundId: Int,
    ): List<PlayerInfoModel> {
        return handle.createQuery(
            """
            SELECT mp.playerId , u.username, h.id as handId, h.handType,h.hand_rank
            FROM dbo.MATCH_PLAYERS mp
            JOIN dbo.USERS u ON mp.playerId = u.id
            LEFT JOIN dbo.HANDS h ON mp.matchId = h.matchId AND mp.playerId = h.playerId AND h.round_number = :roundId
            WHERE mp.matchId = :matchId
            ORDER BY mp.playerId
            """,
        )
            .bind("matchId", matchId)
            .bind("roundId", roundId)
            .mapTo(PlayerInfoModel::class.java)
            .list()
    }
}
