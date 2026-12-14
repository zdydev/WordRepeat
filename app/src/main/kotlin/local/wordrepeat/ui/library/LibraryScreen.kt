package local.wordrepeat.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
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
                "还没有单词。去播放页顶部加词，或到「我的」导入备份。"
            }
            else
            {
                "共 ${state.Words.size} 个 · 当前显示 ${state.VisibleWords.size} 个"
            },
            accentTag = "点开管理",
            filterLabel = state.FilterLabel,
            filterOptions = viewModel.FilterOptions(),
            selectedFilterIndex = LibraryFilter.entries.indexOf(state.Filter).coerceAtLeast(0),
            onFilterSelected = viewModel::SetFilter,
        )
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
                    text = "播放页顶部可快速加词；备份与划词在「我的」。",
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
