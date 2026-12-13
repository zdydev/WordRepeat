package local.wordrepeat.ui.input

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun InputScreen(
    modifier: Modifier = Modifier,
    viewModel: InputScreenViewModel = viewModel(),
)
{
    val state by viewModel.UiState.collectAsStateWithLifecycle()
    InputScreenContent(
        state = state,
        onDraftChange = viewModel::OnDraftChange,
        onFillPack = viewModel::FillDevAiPack,
        onImportPack = viewModel::ImportDevAiPack,
        onImport = viewModel::Import,
        modifier = modifier,
    )
}

@Composable
fun InputScreenContent(
    state: InputUiState,
    onDraftChange: (String) -> Unit,
    onFillPack: () -> Unit,
    onImportPack: () -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
)
{
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    )
    {
        Text(
            text = "录入",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "一次粘贴多个单词或短语，每行一个。也可一键导入 AI / 开发词包。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        )
        {
            OutlinedButton(
                onClick = onFillPack,
                enabled = !state.IsImporting,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
            )
            {
                Text("预览词包")
            }
            OutlinedButton(
                onClick = onImportPack,
                enabled = !state.IsImporting,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
            )
            {
                Text("导入 ${state.PackCount} 词")
            }
        }

        OutlinedTextField(
            value = state.Draft,
            onValueChange = onDraftChange,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            enabled = !state.IsImporting,
            placeholder = {
                Text("agent\nprompt engineering\narchitecture")
            },
            shape = RoundedCornerShape(20.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            ),
        )

        if (state.IsImporting)
        {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp))
            {
                LinearProgressIndicator(
                    progress = {
                        if (state.ProgressTotal <= 0)
                        {
                            0f
                        }
                        else
                        {
                            state.ProgressCurrent.toFloat() / state.ProgressTotal.toFloat()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = state.Message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        else if (state.Message.isNotBlank())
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
                        shape = RoundedCornerShape(14.dp),
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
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

        Button(
            onClick = onImport,
            enabled = !state.IsImporting && state.Draft.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
            ),
        )
        {
            Text(
                text = if (state.IsImporting) "下载中…" else "确认加入词库",
                style = MaterialTheme.typography.titleMedium,
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}
