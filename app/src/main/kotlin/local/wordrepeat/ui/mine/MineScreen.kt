package local.wordrepeat.ui.mine

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import local.wordrepeat.data.WordBackup
import local.wordrepeat.ui.common.PageHeader
import local.wordrepeat.ui.common.SoftBanner
import local.wordrepeat.ui.common.SoftPanel
import local.wordrepeat.ui.input.LanReceivePanel
import local.wordrepeat.ui.theme.SoftRadii

@Composable
fun MineScreen(
    modifier: Modifier = Modifier,
    viewModel: MineScreenViewModel = viewModel(),
)
{
    val state by viewModel.UiState.collectAsStateWithLifecycle()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(WordBackup.MimeType),
    ) { uri ->
        if (uri != null)
        {
            viewModel.ExportBackup(uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null)
        {
            viewModel.OfferImport(uri)
        }
    }

    LaunchedEffect(state.Toast)
    {
        if (state.Toast.isNotBlank())
        {
            delay(2600)
            viewModel.ConsumeToast()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    )
    {
        PageHeader(
            title = "我的",
            subtitle = "划词同步、备份与词库工具",
            accentTag = "个人工具",
        )

        SoftPanel(
            tonal = MaterialTheme.colorScheme.surfaceContainerLowest,
            radius = SoftRadii.Card,
        )
        {
            Text("词库概览", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(10.dp))
            StatRow("单词总数", "${state.WordCount}")
            StatRow("缺释义", "${state.MissingMeaningCount}")
            StatRow("练得少（≤2 次）", "${state.LowPracticeCount}")
        }

        LanReceivePanel()

        SoftPanel(
            tonal = MaterialTheme.colorScheme.surfaceContainerLowest,
            radius = SoftRadii.Card,
        )
        {
            Text("备份与恢复", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "导出 zip（含音频与播放设置），重装后可导入。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            )
            {
                FilledTonalButton(
                    onClick = { exportLauncher.launch(viewModel.SuggestExportFileName()) },
                    enabled = !state.Busy && state.WordCount > 0,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(SoftRadii.Field),
                )
                {
                    Text("导出备份")
                }
                FilledTonalButton(
                    onClick = {
                        importLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                    },
                    enabled = !state.Busy,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(SoftRadii.Field),
                )
                {
                    Text("导入备份")
                }
            }
        }

        SoftPanel(
            tonal = MaterialTheme.colorScheme.surfaceContainerLowest,
            radius = SoftRadii.Card,
        )
        {
            Text("起步词包", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "一键导入约 ${state.PackCount} 个计算机 / 开发口语词。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            FilledTonalButton(
                onClick = viewModel::ImportStarterPack,
                enabled = !state.Busy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(SoftRadii.Field),
            )
            {
                Text("导入起步 ${state.PackCount} 词")
            }
        }

        if (state.Busy)
        {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            )
            {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text(
                    text = "处理中…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (state.Toast.isNotBlank())
        {
            SoftBanner(text = state.Toast, isError = state.ToastIsError)
        }
    }

    if (state.PendingImportUri != null)
    {
        AlertDialog(
            onDismissRequest = viewModel::CancelImport,
            title = { Text("导入备份") },
            text = {
                Text("合并到现有词库：同名词更新，新词追加。\n整库恢复：清空当前词库后完整替换（适合重装）。")
            },
            confirmButton = {
                TextButton(onClick = { viewModel.ConfirmImport(replaceAll = false) })
                {
                    Text("合并导入")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { viewModel.ConfirmImport(replaceAll = true) })
                    {
                        Text("整库恢复")
                    }
                    TextButton(onClick = viewModel::CancelImport)
                    {
                        Text("取消")
                    }
                }
            },
        )
    }
}

@Composable
private fun StatRow(label: String, value: String)
{
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    )
    {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
