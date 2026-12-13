package local.wordrepeat.data

import kotlinx.serialization.Serializable

@Serializable
data class WordEntity(
    val Word: String,
    val AudioPath: String,
    val AddedAt: Long,
    val PlayCount: Int = 0,
    val LastPlayed: Long = 0L,
)
