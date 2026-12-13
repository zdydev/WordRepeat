package local.wordrepeat.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import local.wordrepeat.data.WordEntity
import local.wordrepeat.ui.theme.SoftRadii

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordManageSheet(
    word: WordEntity,
    busy: Boolean,
    message: String,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onRefresh: () -> Unit,
    onSave: (meaningZh: String, note: String) -> Unit,
    onDelete: () -> Unit,
)
{
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var meaning by remember(word.Word, word.MeaningZh) { mutableStateOf(word.MeaningZh) }
    var note by remember(word.Word, word.Note) { mutableStateOf(word.Note) }

    LaunchedEffect(word.MeaningZh, word.Note)
    {
        meaning = word.MeaningZh
        note = word.Note
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(topStart = SoftRadii.Hero, topEnd = SoftRadii.Hero),
    )
    {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                        text = word.Word,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (word.Phonetic.isNotBlank())
                    {
                        Text(
                            text = word.Phonetic,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                SoftActionIcon(
                    onClick = onPlay,
                    enabled = !busy,
                    icon = Icons.Outlined.VolumeUp,
                    contentDescription = "试听发音",
                )
                SoftActionIcon(
                    onClick = onRefresh,
                    enabled = !busy,
                    icon = Icons.Outlined.Refresh,
                    contentDescription = "重新获取发音和释义",
                )
                SoftActionIcon(
                    onClick = onDelete,
                    enabled = !busy,
                    icon = Icons.Outlined.Delete,
                    contentDescription = "删除",
                    danger = true,
                )
            }

            Text(
                text = "中文意思（可改）",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = meaning,
                onValueChange = { meaning = it },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(SoftRadii.Field),
                placeholder = { Text("自动拉取后可在这里改") },
                colors = softFieldColors(),
            )

            Text(
                text = "我的关联（短语 / 句子）",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(SoftRadii.Field),
                placeholder = { Text("例如：coding agent / multi-agent system") },
                colors = softFieldColors(),
            )

            if (message.isNotBlank())
            {
                SoftBanner(text = message, isError = false)
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            )
            {
                FilledTonalButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    enabled = !busy,
                    shape = RoundedCornerShape(SoftRadii.Field),
                )
                {
                    Text("关闭")
                }
                Button(
                    onClick = { onSave(meaning, note) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    enabled = !busy,
                    shape = RoundedCornerShape(SoftRadii.Field),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                )
                {
                    Text(if (busy) "处理中…" else "保存")
                }
            }
        }
    }
}

@Composable
private fun SoftActionIcon(
    onClick: () -> Unit,
    enabled: Boolean,
    icon: ImageVector,
    contentDescription: String,
    danger: Boolean = false,
)
{
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = if (danger)
            {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
            }
            else
            {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            contentColor = if (danger)
            {
                MaterialTheme.colorScheme.error
            }
            else
            {
                MaterialTheme.colorScheme.onSurface
            },
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
    {
        Icon(imageVector = icon, contentDescription = contentDescription)
    }
}

@Composable
private fun softFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
)
