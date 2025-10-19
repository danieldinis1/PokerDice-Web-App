package pt.isel.repository.mem

import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.Token
import pt.isel.domain.TokenValidationInformation
import pt.isel.domain.User
import pt.isel.repository.RepositoryUser
import java.time.Instant
import kotlin.collections.firstOrNull
import kotlin.collections.remove
import kotlin.compareTo

class RepositoryUserInMem : RepositoryUser {
    private val users = mutableMapOf<Int, User>()
    private val tokens = mutableListOf<Token>()
    private val usersByUsername = mutableMapOf<String, User>()

    override fun createUser(
        name: String,
        passwordValidation: PasswordValidationInformation,
    ): User {
        // Assume-se que o ID é gerado em outro lugar, ou que a lógica é baseada no uso de Map
        val id = users.size + 1 // Simulação básica de auto-incremento
        val user = User(id, name, passwordValidation, 0, 0)
        users[id] = user
        usersByUsername[name] = user
        return user
    }

    override fun updateTokenLastUsed(
        token: Token,
        now: Instant,
    ): Int {
        tokens.removeIf { it.tokenValidation == token.tokenValidation }
        tokens.add(token)
        return 1
    }

    override fun getUserByUsername(username: String): User? =
        usersByUsername[username] ?: users.values.firstOrNull { it.username == username }?.also {
            usersByUsername[username] = it
        }

    override fun getTokenByValidationInfo(tokenValidationInfo: TokenValidationInformation): Pair<User, Token>? =
        tokens.firstOrNull { it.tokenValidation == tokenValidationInfo }?.let {
            val user = findById(it.userId)
            requireNotNull(user)
            user to it
        }

    override fun createToken(
        token: Token,
        maxTokens: Int,
    ) {
        val userTokens = tokens.filter { it.userId == token.userId }
        if (userTokens.size >= maxTokens) {
            val oldest = userTokens.minByOrNull { it.lastUsedAt }
            if (oldest != null) {
                tokens.remove(oldest)
            }
        }
        tokens.add(token)
    }

    override fun awardWinnings(
        userId: Int,
        noPlayers: Int,
        bet: Int,
    ) {
        val user = users[userId] ?: return // CORRIGIDO: Usa Map Lookup
        val winnings = (bet * noPlayers)
        val updated = user.copy(balance = user.balance + winnings)
        users[userId] = updated // CORRIGIDO: Usa Map Update
        usersByUsername[user.username] = updated
    }

    override fun removeTokenByValidationInfo(tokenValidationInfo: TokenValidationInformation): Int {
        val count = tokens.count { it.tokenValidation == tokenValidationInfo }
        tokens.removeAll { it.tokenValidation == tokenValidationInfo }
        return count
    }

    override fun deductBalanceAndIncrementBets(
        userId: Int,
        amount: Int,
    ) {
        val user = users[userId] ?: return // CORRIGIDO: Usa Map Lookup
        val updated =
            user.copy(
                balance = user.balance - amount,
                totalBetsPlaced = user.totalBetsPlaced + 1,
            )
        users[userId] = updated // CORRIGIDO: Usa Map Update
        usersByUsername[user.username] = updated
    }

    override fun findById(id: Int): User? = users[id] // CORRIGIDO: Usa Map Lookup

    override fun findAll(): List<User> = users.values.toList() // CORRIGIDO: Retorna valores do Map

    override fun save(entity: User) {
        users[entity.id] = entity // CORRIGIDO: Salva no Map
        usersByUsername[entity.username] = entity
    }

    override fun deleteById(id: Int) {
        val user = users.remove(id)
        if (user != null) {
            usersByUsername.remove(user.username)
        }
    }

    override fun clear() {
        users.clear()
        tokens.clear()
        usersByUsername.clear()
    }
}
