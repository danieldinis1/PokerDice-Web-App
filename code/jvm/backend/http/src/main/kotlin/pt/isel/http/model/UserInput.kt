package pt.isel.http.model

data class UserInput(
    val name: String,
    val password: String,
    val inviteCode: String? = null,
)
