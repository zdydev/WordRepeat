package local.wordrepeat.ui.library

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import local.wordrepeat.data.WordEntity
import kotlinx.coroutines.delay

@Composable
fun LibraryScreen(
    modifier: Modifier = Modifier,
    viewModel: LibraryScreenViewModel = viewModel(),
)
{
    val state by viewModel.UiState.collectAsStateWithLifecycle()
    val toast by viewModel.Toast.collectAsStateWithLifecycle()

    LaunchedEffect(toast)
    {
        if (toast.isNotBlank())
        {
            delay(1800)
            viewModel.ConsumeToast()
        }
    }

    LibraryScreenContent(
        state = state,
        toast = toast,
        onDelete = viewModel::Delete,
        onRefreshAudio = viewModel::RefreshAudio,
        modifier = modifier,
    )
}

@Composable
fun LibraryScreenContent(
    state: LibraryUiState,
    toast: String,
    onDelete: (String) -> Unit,
    onRefreshAudio: (String) -> Unit,
    modifier: Modifier = Modifier,
)
{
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
                "还没有单词。去录入页粘贴一批吧。"
            }
            else
            {
                "共 ${state.Words.size} 个词 · 左滑删除 · 点刷新可重下发音"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (toast.isNotBlank())
        {
            Text(
                text = toast,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }

        if (state.Words.isEmpty())
        {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            )
            {
                Text(
                    text = "词库为空",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        else
        {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            )
            {
                items(state.Words, key = { it.Word }) { word ->
                    WordRow(
                        word = word,
                        busy = state.BusyWord == word.Word,
                        onDelete = { onDelete(word.Word) },
                        onRefreshAudio = { onRefreshAudio(word.Word) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WordRow(
    word: WordEntity,
    busy: Boolean,
    onDelete: () -> Unit,
    onRefreshAudio: () -> Unit,
)
{
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart)
            {
                onDelete()
                true
            }
            else
            {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            val color by animateColorAsState(
                targetValue = MaterialTheme.colorScheme.errorContainer,
                label = "swipe-bg",
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(color)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            )
            {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "删除",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        },
    )
    {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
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
                Text(
                    text = "播放 ${word.PlayCount} 次",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (busy)
            {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(22.dp),
                    strokeWidth = 2.dp,
                )
            }
            else
            {
                IconButton(onClick = onRefreshAudio)
                {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "重新获取发音",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
