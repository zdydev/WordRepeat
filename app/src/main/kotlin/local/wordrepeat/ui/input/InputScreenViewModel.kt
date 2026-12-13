package local.wordrepeat.ui.input

import androidx.lifecycle.ViewModel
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
import local.wordrepeat.data.DevAiWordPack
import local.wordrepeat.data.WordEntity
import local.wordrepeat.player.PlaybackGateway
import local.wordrepeat.player.PlayerService
import local.wordrepeat.player.PreviewPlayer

data class InputUiState(
    val Draft: String = "",
    val IsBusy: Boolean = false,
    val Message: String = "",
    val IsError: Boolean = false,
    val ListExpanded: Boolean = false,
    val Words: List<WordEntity> = emptyList(),
    val ManagingWord: String? = null,
    val ManageMessage: String = "",
    val PackCount: Int = DevAiWordPack.Count(),
)

class InputScreenViewModel : ViewModel()
{
    private val _form = MutableStateFlow(InputUiState())

    val UiState: StateFlow<InputUiState> =
        combine(
            _form,
            WordRepeatApp.Instance.Words.ObserveWords(),
        ) { form, words ->
            form.copy(Words = words, PackCount = DevAiWordPack.Count())
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            InputUiState(),
        )

    fun OnDraftChange(value: String)
    {
        _form.update {
            it.copy(
                Draft = value,
                Message = if (it.Message.isNotBlank()) "" else it.Message,
                IsError = false,
            )
        }
    }

    fun ToggleList()
    {
        _form.update { it.copy(ListExpanded = !it.ListExpanded) }
    }

    fun AddCurrent()
    {
        if (_form.value.IsBusy)
        {
            return
        }
        val lines = WordText.SplitLines(_form.value.Draft)
        if (lines.isEmpty())
        {
            _form.update {
                it.copy(Message = "粘贴一个单词或短语后再添加", IsError = true)
            }
            return
        }
        val first = lines.first()
        val remaining = lines.drop(1).joinToString("\n")
        viewModelScope.launch {
            val lookingUp = if (WordText.ContainsChinese(first))
            {
                "正在把「$first」译成英文…"
            }
            else
            {
                "正在获取发音和释义…"
            }
            _form.update {
                it.copy(IsBusy = true, Message = lookingUp, IsError = false)
            }
            val result = WordRepeatApp.Instance.Words.AddWordAsync(first)
            if (result.Succeeded && result.Data != null)
            {
                val outcome = result.Data!!
                val english = outcome.Entity.Word
                val baseMessage = if (outcome.TranslatedFrom.isNullOrBlank())
                {
                    "已添加：$english"
                }
                else
                {
                    "已将「${outcome.TranslatedFrom}」译为 $english 并添加"
                }
                _form.update {
                    it.copy(
                        IsBusy = false,
                        Draft = remaining,
                        Message = if (remaining.isBlank())
                        {
                            baseMessage
                        }
                        else
                        {
                            "$baseMessage，输入框还剩 ${WordText.SplitLines(remaining).size} 个"
                        },
                        IsError = false,
                        ListExpanded = true,
                    )
                }
                PlayerService.Send(WordRepeatApp.Instance, PlayerService.ActionRefreshQueue)
            }
            else
            {
                _form.update {
                    it.copy(
                        IsBusy = false,
                        Message = result.ResultMsg.ifBlank { "添加失败" },
                        IsError = true,
                    )
                }
            }
        }
    }

    fun ImportStarterPack()
    {
        if (_form.value.IsBusy)
        {
            return
        }
        viewModelScope.launch {
            _form.update { it.copy(IsBusy = true, IsError = false) }
            val result = WordRepeatApp.Instance.Words.ImportTextAsync(DevAiWordPack.AsImportText()) { current, total, word ->
                _form.update { it.copy(Message = "导入词包 $current/$total · $word") }
            }
            if (result.Succeeded && result.Data != null)
            {
                val summary = result.Data!!
                _form.update {
                    it.copy(
                        IsBusy = false,
                        Message = "词包完成：新增 ${summary.Added}，更新 ${summary.Refreshed}" +
                            if (summary.Failed > 0) "，失败 ${summary.Failed}" else "",
                        IsError = false,
                        ListExpanded = true,
                    )
                }
                PlayerService.Send(WordRepeatApp.Instance, PlayerService.ActionRefreshQueue)
            }
            else
            {
                _form.update {
                    it.copy(
                        IsBusy = false,
                        Message = result.ResultMsg.ifBlank { "词包导入失败" },
                        IsError = true,
                    )
                }
            }
        }
    }

    fun OpenManage(word: String)
    {
        _form.update { it.copy(ManagingWord = word, ManageMessage = "") }
    }

    fun CloseManage()
    {
        PreviewPlayer.Stop()
        _form.update { it.copy(ManagingWord = null, ManageMessage = "") }
    }

    fun PlayManaged(word: WordEntity)
    {
        // 列表/管理里的播放走全局配置（重复、跟读间隔、读中文等）
        PlaybackGateway.PlayFrom(WordRepeatApp.Instance, word.Word)
    }

    fun RefreshManaged(word: String)
    {
        viewModelScope.launch {
            _form.update { it.copy(IsBusy = true, ManageMessage = "正在重新获取发音和释义…") }
            val result = WordRepeatApp.Instance.Words.RefreshAudioAndMeaningAsync(word)
            _form.update {
                it.copy(
                    IsBusy = false,
                    ManageMessage = if (result.Succeeded) "已更新" else result.ResultMsg,
                )
            }
        }
    }

    fun SaveManaged(word: String, meaningZh: String, note: String)
    {
        viewModelScope.launch {
            _form.update { it.copy(IsBusy = true) }
            val result = WordRepeatApp.Instance.Words.UpdateDetailsAsync(word, meaningZh, note)
            _form.update {
                it.copy(
                    IsBusy = false,
                    ManageMessage = if (result.Succeeded) "已保存" else result.ResultMsg,
                )
            }
        }
    }

    fun DeleteManaged(word: String)
    {
        viewModelScope.launch {
            _form.update { it.copy(IsBusy = true) }
            val result = WordRepeatApp.Instance.Words.DeleteAsync(word)
            if (result.Succeeded)
            {
                PreviewPlayer.Stop()
                _form.update {
                    it.copy(
                        IsBusy = false,
                        ManagingWord = null,
                        ManageMessage = "",
                        Message = "已删除 $word",
                        IsError = false,
                    )
                }
                PlayerService.Send(WordRepeatApp.Instance, PlayerService.ActionRefreshQueue)
            }
            else
            {
                _form.update {
                    it.copy(IsBusy = false, ManageMessage = result.ResultMsg)
                }
            }
        }
    }

    override fun onCleared()
    {
        PreviewPlayer.Stop()
        super.onCleared()
    }
}
