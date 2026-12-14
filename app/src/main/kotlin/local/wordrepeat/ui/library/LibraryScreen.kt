package local.wordrepeat.ui.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import local.wordrepeat.data.WordBackup
import local.wordrepeat.data.WordEntity
import local.wordrepeat.ui.common.PageHeader
import local.wordrepeat.ui.common.SoftBanner
import local.wordrepeat.ui.common.SoftPanel
import local.wordrepeat.ui.common.SoftWordRow
import local.wordrepeat.ui.common.WordManageSheet
import local.wordrepeat.ui.theme.SoftRadii

@Composable
fun LibraryScreen(
    modifier: Modifier = Modifier,
    viewModel: LibraryScreenViewModel = viewModel(),
)
{
    val state by viewModel.UiState.collectAsStateWithLifecycle()
    val managing = state.Words.firstOrNull { it.Word == state.ManagingWord }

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
            .padding(horizontal = 20.dp, vertical = 16.dp),
    )
    {
        PageHeader(
            title = "词库",
            subtitle = if (state.Words.isEmpty())
            {
                "还没有单词。去录入页粘贴添加，或导入备份。"
            }
            else
            {
                "共 ${state.Words.size} 个 · 当前显示 ${state.VisibleWords.size} 个"
            },
            accentTag = "备份可导",
            filterLabel = state.FilterLabel,
            filterOptions = viewModel.FilterOptions(),
            selectedFilterIndex = LibraryFilter.entries.indexOf(state.Filter).coerceAtLeast(0),
            onFilterSelected = viewModel::SetFilter,
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        )
        {
            FilledTonalButton(
                onClick = { exportLauncher.launch(viewModel.SuggestExportFileName()) },
                enabled = !state.Busy && state.Words.isNotEmpty(),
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

        if (state.Busy)
        {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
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

        Spacer(modifier = Modifier.height(12.dp))

        if (state.Toast.isNotBlank())
        {
            SoftBanner(text = state.Toast, isError = state.ToastIsError)
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (state.Words.isEmpty())
        {
            SoftPanel(
                tonal = MaterialTheme.colorScheme.surfaceContainerLowest,
                radius = SoftRadii.Panel,
            )
            {
                Text(
                    text = "词库为空",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "可以导入以前的备份 zip，或去录入页添加单词。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        else if (state.VisibleWords.isEmpty())
        {
            SoftPanel(
                tonal = MaterialTheme.colorScheme.surfaceContainerLowest,
                radius = SoftRadii.Panel,
            )
            {
                Text(
                    text = "当前筛选没有结果",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "换一个筛选条件试试，例如「全部」。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        else
        {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(SoftRadii.Chip)),
            )
            {
                items(state.VisibleWords, key = { it.Word }) { word ->
                    SoftWordRow(
                        word = word,
                        onOpen = { viewModel.OpenManage(word.Word) },
                        onPlay = { viewModel.Play(word) },
                        subtitle = librarySubtitle(word),
                        footer = "播放 ${word.PlayCount} 次",
                    )
                }
            }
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

    if (managing != null)
    {
        WordManageSheet(
            word = managing,
            busy = state.Busy,
            message = state.ManageMessage,
            onDismiss = viewModel::CloseManage,
            onPlay = { viewModel.Play(managing) },
            onRefresh = { viewModel.Refresh(managing.Word) },
            onSave = { meaning, note -> viewModel.Save(managing.Word, meaning, note) },
            onDelete = { viewModel.Delete(managing.Word) },
        )
    }
}

private fun librarySubtitle(word: WordEntity): String
{
    return buildString {
        if (word.Phonetic.isNotBlank())
        {
            append(word.Phonetic)
            append("  ")
        }
        if (word.MeaningZh.isNotBlank())
        {
            append(word.MeaningZh)
        }
        else
        {
            append("暂无释义")
        }
    }
}
