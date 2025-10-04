package pt.isel.domain

data class User(
    val id: Int,
    val username: String,
    val passwordValidationInfo: PasswordValidationInformation,
    val balance: Int,
)
