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
        text = Whitespace.replace(text, " ")
        // 中文输入保留原样；英文仍转小写
        if (ContainsChinese(text))
        {
            return text
        }
        return text.lowercase(Locale.ROOT)
    }

    fun ContainsChinese(raw: String?): Boolean
    {
        if (raw.isNullOrBlank())
        {
            return false
        }
        for (ch in raw)
        {
            if (ch in '\u4e00'..'\u9fff')
            {
                return true
            }
        }
        return false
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

    /**
     * 录入框取第一条：中文原样保留，英文走规范化。
     */
    fun TakeFirstEntry(raw: String?): Pair<String, String>
    {
        if (raw.isNullOrBlank())
        {
            return "" to ""
        }
        val lines = raw.split('\n', '\r')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (lines.isEmpty())
        {
            return "" to ""
        }
        val firstRaw = lines.first()
        val first = if (ContainsChinese(firstRaw))
        {
            firstRaw
        }
        else
        {
            Normalize(firstRaw)
        }
        val remaining = lines.drop(1).joinToString("\n")
        return first to remaining
    }

    private fun IsEdgePunctuation(ch: Char): Boolean
    {
        return EdgePunctuation.indexOf(ch) >= 0
    }

    private val Whitespace = Regex("\\s+")

    private const val EdgePunctuation = ".,;:!?\"'`，。；：！？、()（）[]【】“”‘’#*~·"
}
