package local.wordrepeat.receive

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LanReceiveStatus(
    val Running: Boolean = false,
    val Port: Int = LanReceivePrefs.DefaultPort,
    val Message: String = "",
)

object LanReceiveHub
{
    private val _state = MutableStateFlow(LanReceiveStatus())
    val State: StateFlow<LanReceiveStatus> = _state.asStateFlow()

    fun Publish(running: Boolean, port: Int = _state.value.Port, message: String = "")
    {
        _state.value = LanReceiveStatus(
            Running = running,
            Port = port,
            Message = message,
        )
    }
}
