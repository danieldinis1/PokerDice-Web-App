package pt.isel.domain

interface TokenEncoder {
    fun createValidationInformation(token: String): TokenValidationInformation

    fun isValidHash(
        token: String,
        validationInfo: TokenValidationInformation,
    ): Boolean
}
