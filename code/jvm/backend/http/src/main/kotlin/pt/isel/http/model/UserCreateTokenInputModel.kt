package pt.isel.http.model

data class UserCreateTokenInputModel(
    val username: String,
    val password: String,
)
