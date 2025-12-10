package pt.isel.domain

data class PlayerInfoModel(
    val id: Int,
    val name: String,
    val hand: String?,
    val handRank: String?,
)
