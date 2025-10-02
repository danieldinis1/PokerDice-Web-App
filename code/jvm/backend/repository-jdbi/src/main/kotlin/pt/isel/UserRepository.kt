package pt.isel

interface UserRepository {
    // fun getUser(userId: Int): User?
    // fun getUser(username: String): User?

    fun createUser(
        username: String,
        // password: Password,
        invitationCode: String,
    ): Int
}
