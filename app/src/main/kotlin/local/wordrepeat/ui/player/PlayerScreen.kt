package local.wordrepeat.ui.player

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import local.wordrepeat.player.PlaybackPrefs

@Composable
fun PlayerScreen(
    modifier: Modifier = Modifier,
    viewModel: PlayerScreenViewModel = viewModel(),
)
{
    val state by viewModel.UiState.collectAsStateWithLifecycle()
    PlayerScreenContent(
        state = state,
        onToggle = viewModel::TogglePlay,
        onNext = viewModel::Next,
        onPrevious = viewModel::Previous,
        onShuffleChange = viewModel::SetShuffle,
        onGapChange = viewModel::SetGapMs,
        onSpeedChange = viewModel::SetSpeed,
        onRepeatChange = viewModel::SetRepeatCount,
        onSpeakMeaningChange = viewModel::SetSpeakMeaning,
        modifier = modifier,
    )
}

@Composable
fun PlayerScreenContent(
    state: PlayerScreenState,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onShuffleChange: (Boolean) -> Unit,
    onGapChange: (Int) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onRepeatChange: (Int) -> Unit,
    onSpeakMeaningChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
)
{
    val snapshot = state.Snapshot
    val repeatLabel = if (snapshot.RepeatIndex > 0 && snapshot.CurrentWord.isNotBlank())
    {
        "第 ${snapshot.RepeatIndex}/${snapshot.RepeatCount} 次"
    }
    else
    {
        "每词 ${snapshot.RepeatCount} 次"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    )
    {
        Text(
            text = "播放",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.Start),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = snapshot.StatusText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.Start),
        )
        Text(
            text = "下方为全局播放设置，词库列表点播放也会用同一套。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.Start)
                .padding(top = 4.dp),
        )

        Spacer(modifier = Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center,
        )
        {
            Column(horizontalAlignment = Alignment.CenterHorizontally)
            {
                Text(
                    text = snapshot.CurrentWord.ifBlank { "—" },
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = if ((snapshot.CurrentWord.length) > 18) 28.sp else 36.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = snapshot.Phonetic.ifBlank { " " },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    contentAlignment = Alignment.Center,
                )
                {
                    Text(
                        text = snapshot.MeaningZh.ifBlank { " " },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "$repeatLabel · 词库 ${state.WordCount} 词",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        )
        {
            FilterChip(
                selected = !snapshot.Shuffle,
                onClick = { onShuffleChange(false) },
                label = { Text("顺序") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
            FilterChip(
                selected = snapshot.Shuffle,
                onClick = { onShuffleChange(true) },
                label = { Text("随机") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
            FilterChip(
                selected = snapshot.SpeakMeaning,
                onClick = { onSpeakMeaningChange(!snapshot.SpeakMeaning) },
                label = { Text("读中文") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "全局设置",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .align(Alignment.Start)
                .padding(bottom = 4.dp),
        )
        SettingsBlock(
            title = "每词重复  ${snapshot.RepeatCount} 次",
            value = snapshot.RepeatCount.toFloat(),
            valueRange = PlaybackPrefs.MinRepeatCount.toFloat()..PlaybackPrefs.MaxRepeatCount.toFloat(),
            steps = PlaybackPrefs.MaxRepeatCount - PlaybackPrefs.MinRepeatCount - 1,
            onValueChange = { onRepeatChange(it.toInt().coerceIn(PlaybackPrefs.MinRepeatCount, PlaybackPrefs.MaxRepeatCount)) },
        )
        Spacer(modifier = Modifier.height(8.dp))
        SettingsBlock(
            title = "跟读间隔  ${"%.1f".format(snapshot.GapMs / 1000f)} 秒",
            value = snapshot.GapMs.toFloat(),
            valueRange = PlaybackPrefs.MinGapMs.toFloat()..PlaybackPrefs.MaxGapMs.toFloat(),
            onValueChange = { onGapChange(it.toInt()) },
        )
        Spacer(modifier = Modifier.height(8.dp))
        SettingsBlock(
            title = "语速  ${"%.2f".format(snapshot.Speed)}x",
            value = snapshot.Speed,
            valueRange = PlaybackPrefs.MinSpeed..PlaybackPrefs.MaxSpeed,
            onValueChange = onSpeedChange,
        )

        Spacer(modifier = Modifier.height(28.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        )
        {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier.size(56.dp),
            )
            {
                Icon(
                    imageVector = Icons.Filled.SkipPrevious,
                    contentDescription = "上一个",
                    modifier = Modifier.size(36.dp),
                )
            }

            IconButton(
                onClick = onToggle,
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
            {
                Icon(
                    imageVector = if (snapshot.IsPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (snapshot.IsPlaying) "暂停" else "播放",
                    modifier = Modifier.size(44.dp),
                )
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier.size(56.dp),
            )
            {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = "下一个",
                    modifier = Modifier.size(36.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SettingsBlock(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    steps: Int = 0,
)
{
    Column(modifier = Modifier.fillMaxWidth())
    {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
        )
    }
}
