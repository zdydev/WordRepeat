package local.wordrepeat.ui.input

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import local.wordrepeat.ui.common.SoftPanel
import local.wordrepeat.ui.theme.SoftRadii

@Composable
fun LanReceivePanel(
    modifier: Modifier = Modifier,
    viewModel: LanReceiveViewModel = viewModel(),
)
{
    val state by viewModel.UiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    SoftPanel(
        modifier = modifier,
        tonal = MaterialTheme.colorScheme.surfaceContainerLow,
        radius = SoftRadii.Card,
        contentPadding = 14.dp,
    )
    {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        )
        {
            Column(modifier = Modifier.weight(1f))
            {
                Text(
                    text = "局域网接收划词",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = if (state.Running) "已开启 · 浏览器插件可推词" else "关闭时插件无法同步",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = state.Running,
                onCheckedChange = viewModel::SetEnabled,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "地址",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = state.Endpoint.ifBlank { "暂无局域网 IP" },
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(top = 2.dp),
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Token",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = state.Token,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(top = 2.dp),
        )

        if (state.Message.isNotBlank())
        {
            Text(
                text = state.Message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        )
        {
            TextButton(
                onClick = {
                    CopyText(context, "endpoint", state.Endpoint)
                    viewModel.NotifyCopied("已复制地址")
                },
                enabled = state.Endpoint.isNotBlank(),
            )
            {
                Text("复制地址")
            }
            TextButton(
                onClick = {
                    CopyText(context, "token", state.Token)
                    viewModel.NotifyCopied("已复制 Token")
                },
            )
            {
                Text("复制 Token")
            }
            TextButton(onClick = viewModel::RotateToken)
            {
                Text("换 Token")
            }
        }
    }
}

private fun CopyText(context: Context, label: String, text: String)
{
    if (text.isBlank())
    {
        return
    }
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}
