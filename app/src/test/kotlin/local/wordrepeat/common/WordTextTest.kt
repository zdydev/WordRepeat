package local.wordrepeat.common

import org.junit.Assert.assertEquals
import org.junit.Test

class WordTextTest
{
    @Test
    fun Normalize_trimsEdgePunctuationAndLowercases()
    {
        assertEquals("apple", WordText.Normalize("  Apple, "))
        assertEquals("look forward to", WordText.Normalize("Look   Forward To"))
        assertEquals("don't", WordText.Normalize("Don't"))
        assertEquals("well-known", WordText.Normalize("\"Well-Known\""))
        assertEquals("", WordText.Normalize("  ，。 "))
        assertEquals("", WordText.Normalize(null))
    }

    @Test
    fun SplitLines_skipsBlanksAndDedupes()
    {
        val words = WordText.SplitLines("Apple,\n\nlook forward to\rApple")
        assertEquals(listOf("apple", "look forward to"), words)
        assertEquals(emptyList<String>(), WordText.SplitLines(" \n "))
    }

    @Test
    fun Chinese_inputIsDetectedAndKept()
    {
        assertEquals(true, WordText.ContainsChinese("测试"))
        assertEquals(false, WordText.ContainsChinese("agent"))
        assertEquals("测试", WordText.Normalize("  测试  "))
    }
}
