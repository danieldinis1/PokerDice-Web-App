package pt.isel.domain

import java.security.MessageDigest
import java.util.Base64

class Sha256TokenEncoder : TokenEncoder {
    override fun createValidationInformation(token: String): TokenValidationInformation = TokenValidationInformation(hash(token))

    override fun isValidHash(
        token: String,
        validationInfo: TokenValidationInformation,
    ): Boolean = hash(token) == validationInfo.validationInfo

    private fun hash(input: String): String {
        val messageDigest = MessageDigest.getInstance("SHA256")
        return Base64.getUrlEncoder().encodeToString(
            messageDigest.digest(
                Charsets.UTF_8.encode(input).array(),
            ),
        )
    }
}
