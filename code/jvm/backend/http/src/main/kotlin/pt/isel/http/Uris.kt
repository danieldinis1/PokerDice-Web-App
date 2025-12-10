package pt.isel.http

import org.springframework.web.util.UriTemplate
import java.net.URI

object Uris {
    const val PREFIX = "/api"
    const val HOME = PREFIX

    fun home(): URI = URI(HOME)

    object Users {
        const val CREATE = "$PREFIX/users"
        const val TOKEN = "$PREFIX/users/token"
        const val LOGOUT = "$PREFIX/logout"
        const val GET_BY_ID = "$PREFIX/users/{id}"
        const val HOME = "$PREFIX/me"
        const val ADD_BALANCE = "$PREFIX/me/balance"

        fun byId(id: Int): URI = UriTemplate(GET_BY_ID).expand(id)

        fun home(): URI = URI(HOME)

        fun login(): URI = URI(TOKEN)

        fun register(): URI = URI(CREATE)

        fun addBalance(): URI = URI(ADD_BALANCE)
    }

    object Lobbies {
        const val CREATE = "$PREFIX/lobbies"
        const val GET_BY_ID = "$PREFIX/lobbies/{id}"
        const val GET_ALL = "$PREFIX/lobbies"
        const val JOIN = "$PREFIX/lobbies/{id}/join"
        const val LEAVE = "$PREFIX/lobbies/{id}/leave"
        const val LISTEN = "$PREFIX/lobbies/listen"

        fun byId(id: Int): URI = UriTemplate(GET_BY_ID).expand(id)

        fun create(): URI = URI(CREATE)

        fun getAll(): URI = URI(GET_ALL)

        fun join(id: Int): URI = UriTemplate(JOIN).expand(id)

        fun leave(id: Int): URI = UriTemplate(LEAVE).expand(id)

        fun listen(): URI = URI(LISTEN)
    }

    object Matches {
        const val CREATE = "$PREFIX/matches"
        const val GET_BY_ID = "$PREFIX/matches/{id}"
        const val ROLL_DICE = "$PREFIX/matches/{matchId}/rounds/{roundNumber}/roll"
        const val GET_HANDS = "$PREFIX/matches/{matchId}/rounds/{roundNumber}/hands"
        const val SKIP_TURN = "$PREFIX/matches/{matchId}/rounds/{roundNumber}/skip"
        const val GET_TURN = "$PREFIX/matches/{matchId}/rounds/{roundNumber}/turn"
        const val GET_PLAYERS = "$PREFIX/matches/{matchId}/rounds/{roundId}/players"
        const val LISTEN = "$PREFIX/matches/{matchId}/listen"

        fun byId(id: Int): URI = UriTemplate(GET_BY_ID).expand(id)

        fun create(): URI = URI(CREATE)

        fun listen(matchId: Int): URI = UriTemplate(LISTEN).expand(matchId)
    }

    object Invites {
        const val CREATE = "$PREFIX/invites"
        const val GET_MY_INVITES = "$PREFIX/me/invites"

        fun create(): URI = URI(CREATE)

        fun getMyInvites(): URI = URI(GET_MY_INVITES)
    }
}
