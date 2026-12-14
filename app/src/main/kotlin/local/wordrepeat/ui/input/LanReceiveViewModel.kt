package local.wordrepeat.ui.input

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import local.wordrepeat.WordRepeatApp
import local.wordrepeat.receive.LanAddresses
import local.wordrepeat.receive.LanReceiveHub
import local.wordrepeat.receive.LanReceiveService

data class LanReceiveUiState(
    val Running: Boolean = false,
    val Endpoint: String = "",
    val Token: String = "",
    val Message: String = "",
)

class LanReceiveViewModel(
    application: Application,
) : AndroidViewModel(application)
{
    private val _app = application as WordRepeatApp
    private val _toast = MutableStateFlow("")
    private var _toastJob: Job? = null

    val UiState: StateFlow<LanReceiveUiState> =
        combine(LanReceiveHub.State, _toast) { hub, toast ->
            val prefs = _app.LanReceive
            val ip = LanAddresses.PrimaryIpv4()
            val port = if (hub.Port > 0) hub.Port else prefs.Port
            LanReceiveUiState(
                Running = hub.Running,
                Endpoint = if (ip.isNullOrBlank()) "" else "http://$ip:$port",
                Token = prefs.Token,
                Message = toast.ifBlank { hub.Message },
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            LanReceiveUiState(
                Running = false,
                Endpoint = "",
                Token = _app.LanReceive.Token,
            ),
        )

    init
    {
        // 进页时刷新一次状态；若上次开启则尝试拉起服务
        val prefs = _app.LanReceive
        LanReceiveHub.Publish(
            running = false,
            port = prefs.Port,
            message = if (prefs.Enabled) "正在恢复…" else "",
        )
        if (prefs.Enabled)
        {
            LanReceiveService.Start(_app)
        }
    }

    fun SetEnabled(enabled: Boolean)
    {
        if (enabled)
        {
            LanReceiveService.Start(_app)
        }
        else
        {
            LanReceiveService.Stop(_app)
        }
    }

    fun RotateToken()
    {
        val wasRunning = LanReceiveHub.State.value.Running
        _app.LanReceive.RotateToken()
        NotifyCopied("Token 已更换")
        if (wasRunning)
        {
            LanReceiveService.Start(_app)
        }
    }

    fun NotifyCopied(message: String)
    {
        _toastJob?.cancel()
        _toast.value = message
        _toastJob = viewModelScope.launch {
            delay(1600)
            _toast.update { "" }
        }
    }
}
