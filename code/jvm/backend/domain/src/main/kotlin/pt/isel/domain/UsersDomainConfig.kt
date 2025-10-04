package pt.isel.domain

import kotlin.time.Duration

data class UsersDomainConfig(
    val tokenSize: Int,
    val tokenExpire: Duration,
    val tokenRollingExpire: Duration,
    val maxTokensPerUser: Int,
    val minPasswordLength: Int,
) {
    init {
        require(tokenSize >= 0) { "Token size must be non-negative" }
        require(tokenExpire.isPositive()) { "Token TTL must be greater than zero" }
        require(tokenRollingExpire.isPositive()) { "Token Rolling TTL must be greater than zero" }
        require(maxTokensPerUser >= 0) { "Max tokens per user must be non-negative" }
        require(minPasswordLength >= 0) { "Min password length must be non-negative" }
    }
}
