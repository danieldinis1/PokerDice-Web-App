package pt.isel.http

object Uris {
    const val PREFIX = "/api"

    object Users {
        const val REGISTER = "$PREFIX/register"
        const val LOGIN = "$PREFIX/login"
        const val LOGOUT = "$PREFIX/logout"
        const val INVITE = "$PREFIX/invite"
        const val INVITED_CHANNELS = "$PREFIX/users/invited"
        const val LISTEN = "$PREFIX/users/listen"
        const val GET_CHANNELS = "$PREFIX/channels"
    }
}
