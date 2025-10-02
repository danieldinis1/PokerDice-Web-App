package pt.isel.domain

data class User(
    val id: Int,
    val password: String,
    val username: String,
    val balance: Int,
)
