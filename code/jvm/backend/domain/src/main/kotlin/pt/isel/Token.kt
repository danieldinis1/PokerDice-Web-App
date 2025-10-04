package pt.isel.domain

import java.time.Instant


data class Token(
    val userId: Int,
    val tokenValidation: TokenValidationInformation,
    val createdAt: Instant,
    val lastUsedAt: Instant,
)
