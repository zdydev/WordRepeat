package local.wordrepeat.player

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlayerSnapshot(
    val IsPlaying: Boolean = false,
    val CurrentWord: String = "",
    val Phonetic: String = "",
    val MeaningZh: String = "",
    val QueueSize: Int = 0,
    val Shuffle: Boolean = false,
    val GapMs: Int = PlaybackPrefs.DefaultGapMs,
    val Speed: Float = PlaybackPrefs.DefaultSpeed,
    val RepeatCount: Int = PlaybackPrefs.DefaultRepeatCount,
    val RepeatIndex: Int = 0,
    val SpeakMeaning: Boolean = true,
    val ChineseFirst: Boolean = false,
    val StatusText: String = "准备就绪",
)

object PlayerStateHub
{
    private val _state = MutableStateFlow(PlayerSnapshot())
    val State: StateFlow<PlayerSnapshot> = _state.asStateFlow()

    fun Publish(snapshot: PlayerSnapshot)
    {
        _state.value = snapshot
    }
}
