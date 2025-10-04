package pt.isel.domain

import kotlinx.datetime.Instant


data class Token(
    val userId: Int,
    val tokenValidation: TokenValidationInformation,
    val createdAt: Instant,
    val lastUsedAt: Instant,
)
