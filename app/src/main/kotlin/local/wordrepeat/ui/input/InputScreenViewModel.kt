package local.wordrepeat.ui.input

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import local.wordrepeat.WordRepeatApp
import local.wordrepeat.data.DevAiWordPack
import local.wordrepeat.player.PlayerService

data class InputUiState(
    val Draft: String = "",
    val IsImporting: Boolean = false,
    val ProgressCurrent: Int = 0,
    val ProgressTotal: Int = 0,
    val ProgressWord: String = "",
    val Message: String = "",
    val IsError: Boolean = false,
    val PackCount: Int = DevAiWordPack.Count(),
)

class InputScreenViewModel : ViewModel()
{
    private val _uiState = MutableStateFlow(InputUiState())
    val UiState: StateFlow<InputUiState> = _uiState.asStateFlow()

    fun OnDraftChange(value: String)
    {
        _uiState.update { it.copy(Draft = value, Message = "") }
    }

    fun FillDevAiPack()
    {
        if (_uiState.value.IsImporting)
        {
            return
        }
        _uiState.update {
            it.copy(
                Draft = DevAiWordPack.AsImportText(),
                Message = "已填入 ${DevAiWordPack.Title}（${DevAiWordPack.Count()} 词），确认后开始下载发音",
                IsError = false,
            )
        }
    }

    fun ImportDevAiPack()
    {
        if (_uiState.value.IsImporting)
        {
            return
        }
        _uiState.update {
            it.copy(Draft = DevAiWordPack.AsImportText(), Message = "", IsError = false)
        }
        Import()
    }

    fun Import()
    {
        val draft = _uiState.value.Draft
        if (draft.isBlank() || _uiState.value.IsImporting)
        {
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    IsImporting = true,
                    ProgressCurrent = 0,
                    ProgressTotal = 0,
                    ProgressWord = "",
                    Message = "正在下载发音…",
                    IsError = false,
                )
            }
            val result = WordRepeatApp.Instance.Words.ImportTextAsync(draft) { current, total, word ->
                _uiState.update {
                    it.copy(
                        ProgressCurrent = current,
                        ProgressTotal = total,
                        ProgressWord = word,
                        Message = "正在下载发音… $current/$total · $word",
                    )
                }
            }
            if (result.Succeeded && result.Data != null)
            {
                val summary = result.Data!!
                val failedPart = if (summary.Failed > 0)
                {
                    "，失败 ${summary.Failed} 个"
                }
                else
                {
                    ""
                }
                _uiState.update {
                    it.copy(
                        IsImporting = false,
                        Draft = "",
                        Message = "完成：新增 ${summary.Added}，更新 ${summary.Refreshed}$failedPart",
                        IsError = false,
                        ProgressWord = "",
                    )
                }
                PlayerService.Send(WordRepeatApp.Instance, PlayerService.ActionRefreshQueue)
            }
            else
            {
                _uiState.update {
                    it.copy(
                        IsImporting = false,
                        Message = result.ResultMsg.ifBlank { "导入失败" },
                        IsError = true,
                    )
                }
            }
        }
    }
}
