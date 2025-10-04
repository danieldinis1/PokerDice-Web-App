package pt.isel

import org.junit.jupiter.api.Test
import pt.isel.domain.Sha256TokenEncoder

class TokenTests {

    private val encoder = Sha256TokenEncoder()
    private val token = "my token"

    @Test
    fun `token in validation information is not equal to original`() {
        val validationInfo = encoder.createValidationInformation(token)
        assert(token != validationInfo.validationInfo)
    }

    @Test
    fun `token is valid for its validation information`() {
        val validationInfo = encoder.createValidationInformation(token)
        assert(encoder.isValidHash(token, validationInfo))

    }


}