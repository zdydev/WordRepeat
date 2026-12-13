package local.wordrepeat.player

import local.wordrepeat.data.WordEntity
import kotlin.math.max
import kotlin.random.Random

object WordQueuePicker
{
    fun Next(
        words: List<WordEntity>,
        shuffle: Boolean,
        lastWord: String?,
        random: Random = Random.Default,
    ): WordEntity?
    {
        if (words.isEmpty())
        {
            return null
        }
        if (!shuffle)
        {
            if (lastWord.isNullOrBlank())
            {
                return words.first()
            }
            val index = words.indexOfFirst { it.Word == lastWord }
            if (index < 0 || index >= words.lastIndex)
            {
                return words.first()
            }
            return words[index + 1]
        }

        val now = System.currentTimeMillis()
        val dayMs = 24L * 60L * 60L * 1000L
        val weighted = words.map { word ->
            val ageSincePlayed = if (word.LastPlayed <= 0L)
            {
                dayMs * 30L
            }
            else
            {
                max(60_000L, now - word.LastPlayed)
            }
            val newBoost = if (now - word.AddedAt < dayMs * 3L)
            {
                2.5
            }
            else
            {
                1.0
            }
            val avoidCurrent = if (words.size > 1 && word.Word == lastWord)
            {
                0.05
            }
            else
            {
                1.0
            }
            word to (ageSincePlayed.toDouble() * newBoost * avoidCurrent)
        }

        val total = weighted.sumOf { it.second }
        if (total <= 0.0)
        {
            return words.random(random)
        }
        var ticket = random.nextDouble() * total
        for ((word, weight) in weighted)
        {
            ticket -= weight
            if (ticket <= 0.0)
            {
                return word
            }
        }
        return weighted.last().first
    }
}
