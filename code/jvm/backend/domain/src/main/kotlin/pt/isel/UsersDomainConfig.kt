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
        require(tokenSize >= 0)
        require(tokenExpire.isPositive())
        require(tokenRollingExpire.isPositive())
        require(maxTokensPerUser >= 0)
        require(minPasswordLength >= 0)
    }
}
