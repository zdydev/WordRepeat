package local.wordrepeat.ui.input

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import local.wordrepeat.data.WordEntity
import local.wordrepeat.ui.common.PageHeader
import local.wordrepeat.ui.common.SoftBanner
import local.wordrepeat.ui.common.SoftWordRow
import local.wordrepeat.ui.common.WordManageSheet
import local.wordrepeat.ui.theme.SoftRadii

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
        PageHeader(
            title = "录入",
            subtitle = "中文会自动译成英文，再下载发音和释义。",
            accentTag = "划词可同步",
        )

        LanReceivePanel()

        OutlinedTextField(
            value = state.Draft,
            onValueChange = onDraftChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.IsBusy,
            maxLines = 1,
            placeholder = { Text("请输入中文或者英文词汇") },
            shape = RoundedCornerShape(SoftRadii.Field),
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
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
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
                    .height(50.dp),
                shape = RoundedCornerShape(SoftRadii.Field),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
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
            FilledTonalButton(
                onClick = onImportPack,
                enabled = !state.IsBusy,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = RoundedCornerShape(SoftRadii.Field),
            )
            {
                Text("起步 ${state.PackCount} 词")
            }
        }

        if (state.Message.isNotBlank())
        {
            SoftBanner(text = state.Message, isError = state.IsError)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(SoftRadii.Card))
                .clickable(onClick = onToggleList)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        )
        {
            Column(modifier = Modifier.weight(1f))
            {
                Text(
                    text = "我的词库",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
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
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (state.ListExpanded)
        {
            if (state.Words.isEmpty())
            {
                Text(
                    text = "列表是空的，先添加一个词吧。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.weight(1f))
            }
            else
            {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
                {
                    items(state.Words, key = { it.Word }) { word ->
                        SoftWordRow(
                            word = word,
                            onOpen = { onOpenManage(word.Word) },
                            onPlay = { onPlayPreview(word) },
                            subtitle = wordSubtitle(word),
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

private fun wordSubtitle(word: WordEntity): String
{
    return buildString {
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
}
