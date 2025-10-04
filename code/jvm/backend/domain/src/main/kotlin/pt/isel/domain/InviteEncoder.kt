package pt.isel.domain

interface InviteEncoder {
    fun createValidationInformation(invite: String): InviteValidationInformation
}
