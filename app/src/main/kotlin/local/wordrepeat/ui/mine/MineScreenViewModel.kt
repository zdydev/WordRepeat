package local.wordrepeat.ui.mine

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import local.wordrepeat.WordRepeatApp
import local.wordrepeat.data.DevAiWordPack
import local.wordrepeat.data.WordBackup
import local.wordrepeat.player.PlayerService

data class MineUiState(
    val WordCount: Int = 0,
    val MissingMeaningCount: Int = 0,
    val LowPracticeCount: Int = 0,
    val PackCount: Int = DevAiWordPack.Count(),
    val Busy: Boolean = false,
    val Toast: String = "",
    val ToastIsError: Boolean = false,
    val PendingImportUri: Uri? = null,
)

class MineScreenViewModel(
    application: Application,
) : AndroidViewModel(application)
{
    private val _app = application as WordRepeatApp
    private val _backup = WordBackup(_app, _app.Store, _app.Prefs)
    private val _busy = MutableStateFlow(false)
    private val _toast = MutableStateFlow("")
    private val _toastIsError = MutableStateFlow(false)
    private val _pendingImportUri = MutableStateFlow<Uri?>(null)

    private data class Tip(
        val Busy: Boolean,
        val Toast: String,
        val ToastIsError: Boolean,
        val PendingImportUri: Uri?,
    )

    val UiState: StateFlow<MineUiState> =
        combine(
            _app.Words.ObserveWords(),
            combine(_busy, _toast, _toastIsError, _pendingImportUri) { busy, toast, err, uri ->
                Tip(busy, toast, err, uri)
            },
        ) { words, tip ->
            MineUiState(
                WordCount = words.size,
                MissingMeaningCount = words.count { it.MeaningZh.isBlank() },
                LowPracticeCount = words.count { it.PlayCount <= 2 },
                PackCount = DevAiWordPack.Count(),
                Busy = tip.Busy,
                Toast = tip.Toast,
                ToastIsError = tip.ToastIsError,
                PendingImportUri = tip.PendingImportUri,
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            MineUiState(),
        )

    fun ImportStarterPack()
    {
        if (_busy.value)
        {
            return
        }
        viewModelScope.launch {
            _busy.value = true
            ShowToast("正在导入起步词包…", isError = false)
            val result = _app.Words.ImportTextAsync(DevAiWordPack.AsImportText()) { _, _, _ -> }
            _busy.value = false
            if (result.Succeeded && result.Data != null)
            {
                val summary = result.Data!!
                ShowToast(
                    "词包完成：新增 ${summary.Added}，更新 ${summary.Refreshed}" +
                        if (summary.Failed > 0) "，失败 ${summary.Failed}" else "",
                    isError = false,
                )
                PlayerService.Send(_app, PlayerService.ActionRefreshQueue)
            }
            else
            {
                ShowToast(result.ResultMsg.ifBlank { "词包导入失败" }, isError = true)
            }
        }
    }

    fun ExportBackup(uri: Uri)
    {
        viewModelScope.launch {
            _busy.value = true
            val result = _backup.ExportToUri(uri)
            _busy.value = false
            ShowToast(
                result.ResultMsg.ifBlank { if (result.Succeeded) "导出成功" else "导出失败" },
                isError = !result.Succeeded,
            )
        }
    }

    fun OfferImport(uri: Uri)
    {
        _pendingImportUri.value = uri
    }

    fun CancelImport()
    {
        _pendingImportUri.value = null
    }

    fun ConfirmImport(replaceAll: Boolean)
    {
        val uri = _pendingImportUri.value ?: return
        _pendingImportUri.value = null
        viewModelScope.launch {
            _busy.value = true
            val result = _backup.ImportFromUri(uri, replaceAll = replaceAll)
            _busy.value = false
            if (result.Succeeded && result.Data != null)
            {
                val summary = result.Data!!
                val extra = buildString {
                    if (summary.AudioCopied > 0) append(" · 音频 ${summary.AudioCopied}")
                    if (summary.SettingsRestored) append(" · 已恢复播放设置")
                }
                ShowToast((result.ResultMsg.ifBlank { "导入完成" }) + extra, isError = false)
                PlayerService.Send(_app, PlayerService.ActionRefreshQueue)
            }
            else
            {
                ShowToast(result.ResultMsg.ifBlank { "导入失败" }, isError = true)
            }
        }
    }

    fun SuggestExportFileName(): String = WordBackup.SuggestFileName()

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
}
