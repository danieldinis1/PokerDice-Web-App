package pt.isel.repository.mem

import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.Token
import pt.isel.domain.TokenValidationInformation
import pt.isel.domain.User
import pt.isel.repository.RepositoryUser
import java.time.Instant
import java.util.concurrent.atomic.AtomicInteger

class RepositoryUserInMem : RepositoryUser {
    private val usersById = mutableMapOf<Int, User>()
    private val usersByUsername = mutableMapOf<String, User>()
    private val tokens = mutableMapOf<String, Pair<User, Token>>()
    private val idSeq = AtomicInteger(1)

    override fun createUser(
        name: String,
        passwordValidation: PasswordValidationInformation
    ): User {
        val id = idSeq.getAndIncrement()
        val user = User(
            id = id,
            username = name,
            passwordValidationInfo = passwordValidation,
            balance = 10,
            totalBetsPlaced = 0
        )
        usersById[id] = user
        usersByUsername[name] = user
        return user
    }

    override fun getUserByUsername(username: String): User? =
        usersByUsername[username]

    override fun getTokenByValidationInfo(tokenValidationInfo: TokenValidationInformation): Pair<User, Token>? =
        tokens.values.find { it.second.tokenValidation == tokenValidationInfo }

    override fun createToken(token: Token, maxTokens: Int) {
        val user = usersById[token.userId] ?: return
        val userTokens = tokens.values.filter { it.first.id == user.id }
        if (userTokens.size >= maxTokens) {
            val toRemove = userTokens.size - maxTokens + 1
            tokens.entries.removeIf { it.value.first.id == user.id && toRemove > 0 }
        }
        tokens[token.tokenValidation.toString()] = user to token
    }

    override fun updateTokenLastUsed(token: Token, now: Instant): Int {
        val entry = tokens[token.tokenValidation.toString()] ?: return 0
        tokens[token.tokenValidation.toString()] = entry.first to token.copy(lastUsedAt = now)
        return 1
    }

    override fun removeTokenByValidationInfo(tokenValidationInfo: TokenValidationInformation): Int {
        val key = tokens.entries.find { it.value.second.tokenValidation == tokenValidationInfo }?.key
        return if (key != null) {
            tokens.remove(key)
            1
        } else 0
    }

    override fun deductBalanceAndIncrementBets(userId: Int, amount: Int) {
        val user = usersById[userId] ?: return
        val updated = user.copy(
            balance = user.balance - amount,
            totalBetsPlaced = user.totalBetsPlaced + 1
        )
        usersById[userId] = updated
        usersByUsername[user.username] = updated
    }

    override fun findById(id: Int): User? = usersById[id]

    override fun findAll(): List<User> = usersById.values.toList()

    override fun save(entity: User) {
        usersById[entity.id] = entity
        usersByUsername[entity.username] = entity
    }

    override fun deleteById(id: Int) {
        val user = usersById.remove(id)
        if (user != null) {
            usersByUsername.remove(user.username)
            tokens.entries.removeIf { it.value.first.id == id }
        }
    }

    override fun clear() {
        usersById.clear()
        usersByUsername.clear()
        tokens.clear()
    }
}
