package local.wordrepeat.common

import java.util.Locale

object WordText
{
    fun Normalize(raw: String?): String
    {
        if (raw.isNullOrBlank())
        {
            return ""
        }
        var text = raw.trim()
        while (text.isNotEmpty() && IsEdgePunctuation(text.first()))
        {
            text = text.substring(1).trim()
        }
        while (text.isNotEmpty() && IsEdgePunctuation(text.last()))
        {
            text = text.substring(0, text.length - 1).trim()
        }
        if (text.isEmpty())
        {
            return ""
        }
        return Whitespace.replace(text, " ").lowercase(Locale.ROOT)
    }

    fun SplitLines(raw: String?): List<String>
    {
        if (raw.isNullOrBlank())
        {
            return emptyList()
        }
        val words = LinkedHashSet<String>()
        val lines = raw.split('\n', '\r')
        for (line in lines)
        {
            val word = Normalize(line)
            if (word.isNotEmpty())
            {
                words.add(word)
            }
        }
        return words.toList()
    }

    private fun IsEdgePunctuation(ch: Char): Boolean
    {
        return EdgePunctuation.indexOf(ch) >= 0
    }

    private val Whitespace = Regex("\\s+")

    private const val EdgePunctuation = ".,;:!?\"'`，。；：！？、()（）[]【】“”‘’#*~·"
}
