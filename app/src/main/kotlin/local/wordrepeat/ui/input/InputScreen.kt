package local.wordrepeat.ui.input

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import local.wordrepeat.data.WordEntity
import local.wordrepeat.ui.common.WordManageSheet

@Composable
fun InputScreen(
    modifier: Modifier = Modifier,
    viewModel: InputScreenViewModel = viewModel(),
)
{
    val state by viewModel.UiState.collectAsStateWithLifecycle()
    val managing = state.Words.firstOrNull { it.Word == state.ManagingWord }

    InputScreenContent(
        state = state,
        onDraftChange = viewModel::OnDraftChange,
        onAdd = viewModel::AddCurrent,
        onToggleList = viewModel::ToggleList,
        onImportPack = viewModel::ImportStarterPack,
        onOpenManage = viewModel::OpenManage,
        onPlayPreview = viewModel::PlayManaged,
        modifier = modifier,
    )

    if (managing != null)
    {
        WordManageSheet(
            word = managing,
            busy = state.IsBusy,
            message = state.ManageMessage,
            onDismiss = viewModel::CloseManage,
            onPlay = { viewModel.PlayManaged(managing) },
            onRefresh = { viewModel.RefreshManaged(managing.Word) },
            onSave = { meaning, note -> viewModel.SaveManaged(managing.Word, meaning, note) },
            onDelete = { viewModel.DeleteManaged(managing.Word) },
        )
    }
}

@Composable
fun InputScreenContent(
    state: InputUiState,
    onDraftChange: (String) -> Unit,
    onAdd: () -> Unit,
    onToggleList: () -> Unit,
    onImportPack: () -> Unit,
    onOpenManage: (String) -> Unit,
    onPlayPreview: (WordEntity) -> Unit,
    modifier: Modifier = Modifier,
)
{
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    )
    {
        Text(
            text = "录入",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "可粘贴英文，也可直接输入中文（如「测试」），会自动译成英文再下载发音。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = state.Draft,
            onValueChange = onDraftChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.IsBusy,
            // 用 maxLines 而非 singleLine，避免部分机型中文输入法组字被打断
            maxLines = 1,
            placeholder = { Text("英文 agent，或中文 测试") },
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    focusManager.clearFocus()
                    onAdd()
                }
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        )
        {
            Button(
                onClick = {
                    focusManager.clearFocus()
                    onAdd()
                },
                enabled = !state.IsBusy && state.Draft.isNotBlank(),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
            )
            {
                if (state.IsBusy && state.ManagingWord == null)
                {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                else
                {
                    Text("添加")
                }
            }
            OutlinedButton(
                onClick = onImportPack,
                enabled = !state.IsBusy,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
            )
            {
                Text("起步 ${state.PackCount} 词")
            }
        }

        if (state.Message.isNotBlank())
        {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = if (state.IsError)
                        {
                            MaterialTheme.colorScheme.errorContainer
                        }
                        else
                        {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        shape = RoundedCornerShape(12.dp),
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
            {
                Text(
                    text = state.Message,
                    color = if (state.IsError)
                    {
                        MaterialTheme.colorScheme.onErrorContainer
                    }
                    else
                    {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onToggleList)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        )
        {
            Column(modifier = Modifier.weight(1f))
            {
                Text(
                    text = "我的词库",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = if (state.Words.isEmpty())
                    {
                        "还没有词"
                    }
                    else
                    {
                        "共 ${state.Words.size} 个 · 喇叭用全局设置播放 · 点开管理"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = if (state.ListExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (state.ListExpanded) "收起" else "展开",
            )
        }

        if (state.ListExpanded)
        {
            if (state.Words.isEmpty())
            {
                Text(
                    text = "列表是空的，先添加一个词吧。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.weight(1f))
            }
            else
            {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
                {
                    items(state.Words, key = { it.Word }) { word ->
                        WordListRow(
                            word = word,
                            onOpen = { onOpenManage(word.Word) },
                            onPlay = { onPlayPreview(word) },
                        )
                    }
                    item { Spacer(modifier = Modifier.height(12.dp)) }
                }
            }
        }
        else
        {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun WordListRow(
    word: WordEntity,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
)
{
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 12.dp),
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
            val subtitle = buildString {
                if (word.Phonetic.isNotBlank())
                {
                    append(word.Phonetic)
                }
                if (word.MeaningZh.isNotBlank())
                {
                    if (isNotEmpty()) append("  ")
                    append(word.MeaningZh)
                }
                if (isEmpty())
                {
                    append("点开管理 · 可补释义和关联")
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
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
