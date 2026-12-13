package local.wordrepeat.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import local.wordrepeat.data.WordEntity
import local.wordrepeat.ui.common.WordManageSheet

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
            delay(1800)
            viewModel.ConsumeToast()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    )
    {
        Text(
            text = "词库",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (state.Words.isEmpty())
            {
                "还没有单词。去录入页粘贴添加。"
            }
            else
            {
                "共 ${state.Words.size} 个词 · 喇叭按全局设置播放 · 点开可管理"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (state.Toast.isNotBlank())
        {
            Text(
                text = state.Toast,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }

        if (state.Words.isEmpty())
        {
            Text(
                text = "词库为空",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 40.dp),
            )
        }
        else
        {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            )
            {
                items(state.Words, key = { it.Word }) { word ->
                    LibraryRow(
                        word = word,
                        onOpen = { viewModel.OpenManage(word.Word) },
                        onPlay = { viewModel.Play(word) },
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

@Composable
private fun LibraryRow(
    word: WordEntity,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
)
{
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    )
    {
        Column(modifier = Modifier.weight(1f))
        {
            Text(
                text = word.Word,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            val line = buildString {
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
            Text(
                text = line,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "播放 ${word.PlayCount} 次",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        IconButton(onClick = onPlay)
        {
            Icon(
                imageVector = Icons.Outlined.VolumeUp,
                contentDescription = "试听",
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
