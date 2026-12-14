package local.wordrepeat.ui.library

import android.app.Application
import androidx.lifecycle.AndroidViewModel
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

enum class LibraryFilter
{
    All,
    HasMeaning,
    NoMeaning,
    LowPractice,
    Recent,
}

data class LibraryUiState(
    val Words: List<WordEntity> = emptyList(),
    val VisibleWords: List<WordEntity> = emptyList(),
    val Filter: LibraryFilter = LibraryFilter.All,
    val FilterLabel: String = "全部",
    val Busy: Boolean = false,
    val ManagingWord: String? = null,
    val ManageMessage: String = "",
    val Toast: String = "",
    val ToastIsError: Boolean = false,
)

class LibraryScreenViewModel(
    application: Application,
) : AndroidViewModel(application)
{
    private val _app = application as WordRepeatApp

    private val _busy = MutableStateFlow(false)
    private val _managingWord = MutableStateFlow<String?>(null)
    private val _manageMessage = MutableStateFlow("")
    private val _toast = MutableStateFlow("")
    private val _toastIsError = MutableStateFlow(false)
    private val _filter = MutableStateFlow(LibraryFilter.All)

    private data class TipState(
        val Toast: String,
        val ToastIsError: Boolean,
        val Filter: LibraryFilter,
    )

    val UiState: StateFlow<LibraryUiState> =
        combine(
            _app.Words.ObserveWords(),
            _busy,
            _managingWord,
            _manageMessage,
            combine(_toast, _toastIsError, _filter) { toast, err, filter ->
                TipState(toast, err, filter)
            },
        ) { words, busy, managing, manageMessage, tip ->
            val visible = ApplyFilter(words, tip.Filter)
            LibraryUiState(
                Words = words,
                VisibleWords = visible,
                Filter = tip.Filter,
                FilterLabel = FilterLabel(tip.Filter),
                Busy = busy,
                ManagingWord = managing,
                ManageMessage = manageMessage,
                Toast = tip.Toast,
                ToastIsError = tip.ToastIsError,
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            LibraryUiState(),
        )

    fun SetFilter(index: Int)
    {
        val next = LibraryFilter.entries.getOrNull(index) ?: LibraryFilter.All
        _filter.value = next
    }

    fun FilterOptions(): List<String>
    {
        return LibraryFilter.entries.map { FilterLabel(it) }
    }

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
        PlaybackGateway.PlayFrom(_app, word.Word)
    }

    fun Refresh(word: String)
    {
        viewModelScope.launch {
            _busy.value = true
            _manageMessage.value = "正在重新获取发音和释义…"
            val result = _app.Words.RefreshAudioAndMeaningAsync(word)
            _busy.value = false
            _manageMessage.value = if (result.Succeeded) "已更新" else result.ResultMsg
        }
    }

    fun Save(word: String, meaningZh: String, note: String)
    {
        viewModelScope.launch {
            _busy.value = true
            val result = _app.Words.UpdateDetailsAsync(word, meaningZh, note)
            _busy.value = false
            _manageMessage.value = if (result.Succeeded) "已保存" else result.ResultMsg
        }
    }

    fun Delete(word: String)
    {
        viewModelScope.launch {
            _busy.value = true
            val result = _app.Words.DeleteAsync(word)
            _busy.value = false
            if (result.Succeeded)
            {
                CloseManage()
                ShowToast("已删除 $word", isError = false)
                PlayerService.Send(_app, PlayerService.ActionRefreshQueue)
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
        _toastIsError.value = false
    }

    private fun ShowToast(message: String, isError: Boolean)
    {
        _toast.value = message
        _toastIsError.value = isError
    }

    override fun onCleared()
    {
        PreviewPlayer.Stop()
        super.onCleared()
    }

    companion object
    {
        fun FilterLabel(filter: LibraryFilter): String
        {
            return when (filter)
            {
                LibraryFilter.All -> "全部"
                LibraryFilter.HasMeaning -> "有释义"
                LibraryFilter.NoMeaning -> "缺释义"
                LibraryFilter.LowPractice -> "练得少"
                LibraryFilter.Recent -> "最近加"
            }
        }

        fun ApplyFilter(words: List<WordEntity>, filter: LibraryFilter): List<WordEntity>
        {
            return when (filter)
            {
                LibraryFilter.All -> words
                LibraryFilter.HasMeaning -> words.filter { it.MeaningZh.isNotBlank() }
                LibraryFilter.NoMeaning -> words.filter { it.MeaningZh.isBlank() }
                LibraryFilter.LowPractice -> words
                    .filter { it.PlayCount <= 2 }
                    .sortedBy { it.PlayCount }
                LibraryFilter.Recent -> words.sortedByDescending { it.AddedAt }.take(40)
            }
        }
    }
}
