package local.wordrepeat.data

import kotlinx.serialization.Serializable

@Serializable
data class WordEntity(
    val Word: String,
    val AudioPath: String,
    val AddedAt: Long,
    val PlayCount: Int = 0,
    val LastPlayed: Long = 0L,
    val MeaningZh: String = "",
    val Phonetic: String = "",
    /** 用户自己写的关联短语 / 句子 */
    val Note: String = "",
)
