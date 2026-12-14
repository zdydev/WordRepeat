package local.wordrepeat.ui.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import local.wordrepeat.WordRepeatApp
import local.wordrepeat.common.WordText
import local.wordrepeat.player.MeaningSpeaker
import local.wordrepeat.player.PlaybackPrefs
import local.wordrepeat.player.PlayerService
import local.wordrepeat.player.PlayerSnapshot
import local.wordrepeat.player.PlayerStateHub

data class PlayerScreenState(
    val Snapshot: PlayerSnapshot = PlayerSnapshot(),
    val WordCount: Int = 0,
    val Draft: String = "",
    val Adding: Boolean = false,
    val AddMessage: String = "",
    val AddIsError: Boolean = false,
)

class PlayerScreenViewModel(
    application: Application,
) : AndroidViewModel(application)
{
    private val _app = application as WordRepeatApp
    private val _draft = MutableStateFlow("")
    private val _adding = MutableStateFlow(false)
    private val _addMessage = MutableStateFlow("")
    private val _addIsError = MutableStateFlow(false)

    private data class AddUi(
        val Draft: String,
        val Adding: Boolean,
        val Message: String,
        val IsError: Boolean,
    )

    val UiState: StateFlow<PlayerScreenState> =
        combine(
            PlayerStateHub.State,
            _app.Words.ObserveWords(),
            combine(_draft, _adding, _addMessage, _addIsError) { draft, adding, msg, err ->
                AddUi(draft, adding, msg, err)
            },
        ) { snapshot, words, add ->
            val current = words.firstOrNull { it.Word == snapshot.CurrentWord }
            val meaning = snapshot.MeaningZh.ifBlank { current?.MeaningZh.orEmpty() }
            PlayerScreenState(
                Snapshot = snapshot.copy(
                    QueueSize = words.size,
                    Phonetic = snapshot.Phonetic.ifBlank { current?.Phonetic.orEmpty() },
                    MeaningZh = MeaningSpeaker.Compact(meaning),
                ),
                WordCount = words.size,
                Draft = add.Draft,
                Adding = add.Adding,
                AddMessage = add.Message,
                AddIsError = add.IsError,
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            PlayerScreenState(),
        )

    fun OnDraftChange(value: String)
    {
        _draft.value = value
        if (_addMessage.value.isNotBlank())
        {
            _addMessage.value = ""
            _addIsError.value = false
        }
    }

    fun AddCurrent()
    {
        if (_adding.value)
        {
            return
        }
        val (first, remaining) = WordText.TakeFirstEntry(_draft.value)
        if (first.isEmpty())
        {
            _addMessage.value = "请输入中文或英文"
            _addIsError.value = true
            return
        }
        viewModelScope.launch {
            _adding.value = true
            _addIsError.value = false
            _addMessage.value = if (WordText.ContainsChinese(first))
            {
                "正在翻译…"
            }
            else
            {
                "正在添加…"
            }
            val result = _app.Words.AddWordAsync(first)
            _adding.value = false
            if (result.Succeeded && result.Data != null)
            {
                val outcome = result.Data!!
                val english = outcome.Entity.Word
                _draft.value = remaining
                _addMessage.value = if (outcome.TranslatedFrom.isNullOrBlank())
                {
                    "已添加 $english"
                }
                else
                {
                    "「${outcome.TranslatedFrom}」→ $english"
                }
                _addIsError.value = false
                // 只刷新队列，不打断当前播放
                PlayerService.Send(_app, PlayerService.ActionRefreshQueue)
            }
            else
            {
                _addMessage.value = result.ResultMsg.ifBlank { "添加失败" }
                _addIsError.value = true
            }
        }
    }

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
        ApplySettings(
            speakMeaning = enabled,
            chineseFirst = if (enabled) null else false,
        )
    }

    fun SetChineseFirst(enabled: Boolean)
    {
        ApplySettings(
            speakMeaning = if (enabled) true else null,
            chineseFirst = enabled,
        )
    }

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
