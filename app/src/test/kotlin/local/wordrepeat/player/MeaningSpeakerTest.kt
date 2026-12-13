package local.wordrepeat.player

import org.junit.Assert.assertEquals
import org.junit.Test

class MeaningSpeakerTest
{
    @Test
    fun Compact_TakesFirstSynonymOfUpToTwoSenses()
    {
        assertEquals("A，C", MeaningSpeaker.Compact("A，B;C,D"))
        assertEquals("A，C", MeaningSpeaker.Compact("A，B；C，D"))
        assertEquals("测试，概括", MeaningSpeaker.Compact("n. 测试，试验；v. 概括，总结"))
        assertEquals("延迟", MeaningSpeaker.Compact("n. 延迟，潜伏期"))
        assertEquals("", MeaningSpeaker.Compact("   "))
    }
}
