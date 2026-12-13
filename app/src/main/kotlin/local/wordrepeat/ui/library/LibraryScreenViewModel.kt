package local.wordrepeat.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import local.wordrepeat.WordRepeatApp
import local.wordrepeat.data.WordEntity
import local.wordrepeat.player.PlaybackGateway
import local.wordrepeat.player.PlayerService
import local.wordrepeat.player.PreviewPlayer

data class LibraryUiState(
    val Words: List<WordEntity> = emptyList(),
    val Busy: Boolean = false,
    val ManagingWord: String? = null,
    val ManageMessage: String = "",
    val Toast: String = "",
)

class LibraryScreenViewModel : ViewModel()
{
    private val _busy = MutableStateFlow(false)
    private val _managingWord = MutableStateFlow<String?>(null)
    private val _manageMessage = MutableStateFlow("")
    private val _toast = MutableStateFlow("")

    val UiState: StateFlow<LibraryUiState> =
        combine(
            WordRepeatApp.Instance.Words.ObserveWords(),
            _busy,
            _managingWord,
            _manageMessage,
            _toast,
        ) { words, busy, managing, manageMessage, toast ->
            LibraryUiState(
                Words = words,
                Busy = busy,
                ManagingWord = managing,
                ManageMessage = manageMessage,
                Toast = toast,
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            LibraryUiState(),
        )

    fun OpenManage(word: String)
    {
        _managingWord.value = word
        _manageMessage.value = ""
    }

    fun CloseManage()
    {
        PreviewPlayer.Stop()
        _managingWord.value = null
        _manageMessage.value = ""
    }

    fun Play(word: WordEntity)
    {
        PlaybackGateway.PlayFrom(WordRepeatApp.Instance, word.Word)
    }

    fun Refresh(word: String)
    {
        viewModelScope.launch {
            _busy.value = true
            _manageMessage.value = "正在重新获取发音和释义…"
            val result = WordRepeatApp.Instance.Words.RefreshAudioAndMeaningAsync(word)
            _busy.value = false
            _manageMessage.value = if (result.Succeeded) "已更新" else result.ResultMsg
        }
    }

    fun Save(word: String, meaningZh: String, note: String)
    {
        viewModelScope.launch {
            _busy.value = true
            val result = WordRepeatApp.Instance.Words.UpdateDetailsAsync(word, meaningZh, note)
            _busy.value = false
            _manageMessage.value = if (result.Succeeded) "已保存" else result.ResultMsg
        }
    }

    fun Delete(word: String)
    {
        viewModelScope.launch {
            _busy.value = true
            val result = WordRepeatApp.Instance.Words.DeleteAsync(word)
            _busy.value = false
            if (result.Succeeded)
            {
                CloseManage()
                _toast.value = "已删除 $word"
                PlayerService.Send(WordRepeatApp.Instance, PlayerService.ActionRefreshQueue)
            }
            else
            {
                _manageMessage.value = result.ResultMsg
            }
        }
    }

    fun ConsumeToast()
    {
        _toast.value = ""
    }

    override fun onCleared()
    {
        PreviewPlayer.Stop()
        super.onCleared()
    }
}
