package local.wordrepeat.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import local.wordrepeat.WordRepeatApp
import local.wordrepeat.data.WordEntity
import local.wordrepeat.player.PlayerService

data class LibraryUiState(
    val Words: List<WordEntity> = emptyList(),
    val BusyWord: String? = null,
)

class LibraryScreenViewModel : ViewModel()
{
    private val _busyWord = MutableStateFlow<String?>(null)
    private val _toast = MutableStateFlow("")

    val UiState: StateFlow<LibraryUiState> =
        combine(
            WordRepeatApp.Instance.Words.ObserveWords(),
            _busyWord,
        ) { words, busy ->
            LibraryUiState(Words = words, BusyWord = busy)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            LibraryUiState(),
        )

    val Toast: StateFlow<String> = _toast.asStateFlow()

    fun Delete(word: String)
    {
        viewModelScope.launch {
            _busyWord.value = word
            val result = WordRepeatApp.Instance.Words.DeleteAsync(word)
            _busyWord.value = null
            if (result.Succeeded)
            {
                _toast.value = "已删除 $word"
                PlayerService.Send(WordRepeatApp.Instance, PlayerService.ActionRefreshQueue)
            }
            else
            {
                _toast.value = result.ResultMsg
            }
        }
    }

    fun RefreshAudio(word: String)
    {
        viewModelScope.launch {
            _busyWord.value = word
            _toast.value = "正在重新获取发音…"
            val result = WordRepeatApp.Instance.Words.RefreshAudioAsync(word)
            _busyWord.value = null
            _toast.value = if (result.Succeeded)
            {
                "已更新发音：$word"
            }
            else
            {
                result.ResultMsg
            }
        }
    }

    fun ConsumeToast()
    {
        _toast.value = ""
    }
}
