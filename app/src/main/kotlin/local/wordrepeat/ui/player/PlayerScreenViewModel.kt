package local.wordrepeat.ui.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import local.wordrepeat.WordRepeatApp
import local.wordrepeat.player.MeaningSpeaker
import local.wordrepeat.player.PlaybackPrefs
import local.wordrepeat.player.PlayerService
import local.wordrepeat.player.PlayerSnapshot
import local.wordrepeat.player.PlayerStateHub

data class PlayerScreenState(
    val Snapshot: PlayerSnapshot = PlayerSnapshot(),
    val WordCount: Int = 0,
)

class PlayerScreenViewModel(
    application: Application,
) : AndroidViewModel(application)
{
    private val _app = application as WordRepeatApp

    val UiState: StateFlow<PlayerScreenState> =
        combine(
            PlayerStateHub.State,
            _app.Words.ObserveWords(),
        ) { snapshot, words ->
            val current = words.firstOrNull { it.Word == snapshot.CurrentWord }
            val meaning = snapshot.MeaningZh.ifBlank { current?.MeaningZh.orEmpty() }
            PlayerScreenState(
                Snapshot = snapshot.copy(
                    QueueSize = words.size,
                    Phonetic = snapshot.Phonetic.ifBlank { current?.Phonetic.orEmpty() },
                    MeaningZh = MeaningSpeaker.Compact(meaning),
                ),
                WordCount = words.size,
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            PlayerScreenState(),
        )

    fun TogglePlay()
    {
        PlayerService.Send(getApplication(), PlayerService.ActionToggle)
    }

    fun Next()
    {
        PlayerService.Send(getApplication(), PlayerService.ActionNext)
    }

    fun Previous()
    {
        PlayerService.Send(getApplication(), PlayerService.ActionPrevious)
    }

    fun SetShuffle(enabled: Boolean)
    {
        ApplySettings(shuffle = enabled)
    }

    fun SetGapMs(gapMs: Int)
    {
        ApplySettings(gapMs = gapMs)
    }

    fun SetSpeed(speed: Float)
    {
        ApplySettings(speed = speed)
    }

    fun SetRepeatCount(count: Int)
    {
        ApplySettings(repeatCount = count)
    }

    fun SetSpeakMeaning(enabled: Boolean)
    {
        // 关掉「读中文」时一并关掉「先中后英」
        ApplySettings(
            speakMeaning = enabled,
            chineseFirst = if (enabled) null else false,
        )
    }

    fun SetChineseFirst(enabled: Boolean)
    {
        // 打开「先中后英」时自动打开「读中文」
        ApplySettings(
            speakMeaning = if (enabled) true else null,
            chineseFirst = enabled,
        )
    }

    /** 先英后中：开读中文且不中文优先 */
    fun SetEnglishThenChinese()
    {
        ApplySettings(speakMeaning = true, chineseFirst = false)
    }

    private fun ApplySettings(
        shuffle: Boolean? = null,
        gapMs: Int? = null,
        speed: Float? = null,
        repeatCount: Int? = null,
        speakMeaning: Boolean? = null,
        chineseFirst: Boolean? = null,
    )
    {
        val prefs = _app.Prefs
        val nextShuffle = shuffle ?: prefs.Shuffle
        val nextGap = gapMs ?: prefs.GapMs
        val nextSpeed = speed ?: prefs.Speed
        val nextRepeat = (repeatCount ?: prefs.RepeatCount)
            .coerceIn(PlaybackPrefs.MinRepeatCount, PlaybackPrefs.MaxRepeatCount)
        val nextSpeakMeaning = speakMeaning ?: prefs.SpeakMeaning
        val nextChineseFirst = if (!nextSpeakMeaning)
        {
            false
        }
        else
        {
            chineseFirst ?: prefs.ChineseFirst
        }
        prefs.Shuffle = nextShuffle
        prefs.GapMs = nextGap
        prefs.Speed = nextSpeed
        prefs.RepeatCount = nextRepeat
        prefs.SpeakMeaning = nextSpeakMeaning
        prefs.ChineseFirst = nextChineseFirst
        PlayerService.Send(getApplication(), PlayerService.ActionApplySettings) {
            putExtra(PlayerService.ExtraShuffle, nextShuffle)
            putExtra(PlayerService.ExtraGapMs, nextGap)
            putExtra(PlayerService.ExtraSpeed, nextSpeed)
            putExtra(PlayerService.ExtraRepeatCount, nextRepeat)
            putExtra(PlayerService.ExtraSpeakMeaning, nextSpeakMeaning)
            putExtra(PlayerService.ExtraChineseFirst, nextChineseFirst)
        }
        PlayerStateHub.Publish(
            PlayerStateHub.State.value.copy(
                Shuffle = nextShuffle,
                GapMs = nextGap.coerceIn(PlaybackPrefs.MinGapMs, PlaybackPrefs.MaxGapMs),
                Speed = nextSpeed.coerceIn(PlaybackPrefs.MinSpeed, PlaybackPrefs.MaxSpeed),
                RepeatCount = nextRepeat,
                SpeakMeaning = nextSpeakMeaning,
                ChineseFirst = nextChineseFirst,
            )
        )
    }
}
