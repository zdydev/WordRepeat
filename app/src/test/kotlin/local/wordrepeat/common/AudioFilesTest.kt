package local.wordrepeat.common

import org.junit.Assert.assertEquals
import org.junit.Test

class AudioFilesTest
{
    @Test
    fun FileName_usesWordAndReplacesSpaces()
    {
        assertEquals("screen.mp3", AudioFiles.FileName("Screen"))
        assertEquals("look_forward_to.mp3", AudioFiles.FileName("look forward to"))
        assertEquals("", AudioFiles.FileName("，"))
    }
}
