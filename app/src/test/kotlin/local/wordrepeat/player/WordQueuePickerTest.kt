package local.wordrepeat.player

import local.wordrepeat.data.WordEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class WordQueuePickerTest
{
    @Test
    fun sequentialWrapsToFirst()
    {
        val words = listOf(
            WordEntity("a", "/a.mp3", 1L),
            WordEntity("b", "/b.mp3", 2L),
            WordEntity("c", "/c.mp3", 3L),
        )
        val next = WordQueuePicker.Next(words, shuffle = false, lastWord = "c")
        assertEquals("a", next?.Word)
    }

    @Test
    fun sequentialAdvances()
    {
        val words = listOf(
            WordEntity("a", "/a.mp3", 1L),
            WordEntity("b", "/b.mp3", 2L),
        )
        val next = WordQueuePicker.Next(words, shuffle = false, lastWord = "a")
        assertEquals("b", next?.Word)
    }

    @Test
    fun shuffleReturnsSomething()
    {
        val now = System.currentTimeMillis()
        val words = listOf(
            WordEntity("old", "/o.mp3", now - 10_000_000L, lastPlayed = now - 10_000_000L),
            WordEntity("new", "/n.mp3", now, lastPlayed = 0L),
        )
        val next = WordQueuePicker.Next(words, shuffle = true, lastWord = "old", random = Random(1))
        assertNotNull(next)
        assertTrue(next!!.Word == "old" || next.Word == "new")
    }
}
