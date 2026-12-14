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
import androidx.compose.material3.SliderDefaults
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
import local.wordrepeat.ui.common.PageHeader
import local.wordrepeat.ui.common.SoftPanel
import local.wordrepeat.ui.theme.SoftRadii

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
        onChineseFirstChange = viewModel::SetChineseFirst,
        onEnglishThenChinese = viewModel::SetEnglishThenChinese,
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
    onChineseFirstChange: (Boolean) -> Unit = {},
    onEnglishThenChinese: () -> Unit = {},
    modifier: Modifier = Modifier,
)
{
    val snapshot = state.Snapshot

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    )
    {
        PageHeader(
            title = "播放",
            subtitle = "下方设置全局生效，词库喇叭也用同一套。",
            accentTag = "跟读模式",
            modifier = Modifier.align(Alignment.Start),
        )

        Spacer(modifier = Modifier.height(20.dp))

        SoftPanel(
            tonal = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            radius = SoftRadii.Hero,
            contentPadding = 22.dp,
        )
        {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            )
            {
                Text(
                    text = snapshot.CurrentWord.ifBlank { "—" },
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = if ((snapshot.CurrentWord.length) > 18) 28.sp else 34.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = snapshot.Phonetic.ifBlank { " " },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(SoftRadii.Chip))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp),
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
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = ShortPlaybackTip(snapshot.StatusText, snapshot.RepeatIndex, snapshot.RepeatCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        )
        {
            SoftModeChip(
                selected = !snapshot.Shuffle,
                onClick = { onShuffleChange(false) },
                label = "顺序",
                modifier = Modifier.weight(1f),
            )
            SoftModeChip(
                selected = snapshot.Shuffle,
                onClick = { onShuffleChange(true) },
                label = "随机",
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        )
        {
            SoftModeChip(
                selected = snapshot.SpeakMeaning,
                onClick = { onSpeakMeaningChange(!snapshot.SpeakMeaning) },
                label = "读中文",
                modifier = Modifier.weight(1f),
            )
            SoftModeChip(
                selected = snapshot.SpeakMeaning && !snapshot.ChineseFirst,
                onClick = onEnglishThenChinese,
                label = "先英后中",
                modifier = Modifier.weight(1f),
            )
            SoftModeChip(
                selected = snapshot.SpeakMeaning && snapshot.ChineseFirst,
                onClick = { onChineseFirstChange(!snapshot.ChineseFirst) },
                label = "先中后英",
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        SoftPanel(
            tonal = MaterialTheme.colorScheme.surfaceContainerLowest,
            radius = SoftRadii.Panel,
            contentPadding = 18.dp,
        )
        {
            Text(
                text = "全局设置",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(10.dp))
            SettingsBlock(
                title = "每词重复  ${snapshot.RepeatCount} 次",
                value = snapshot.RepeatCount.toFloat(),
                valueRange = PlaybackPrefs.MinRepeatCount.toFloat()..PlaybackPrefs.MaxRepeatCount.toFloat(),
                steps = PlaybackPrefs.MaxRepeatCount - PlaybackPrefs.MinRepeatCount - 1,
                onValueChange = { onRepeatChange(it.toInt().coerceIn(PlaybackPrefs.MinRepeatCount, PlaybackPrefs.MaxRepeatCount)) },
            )
            Spacer(modifier = Modifier.height(6.dp))
            SettingsBlock(
                title = "跟读间隔  ${"%.1f".format(snapshot.GapMs / 1000f)} 秒",
                value = snapshot.GapMs.toFloat(),
                valueRange = PlaybackPrefs.MinGapMs.toFloat()..PlaybackPrefs.MaxGapMs.toFloat(),
                onValueChange = { onGapChange(it.toInt()) },
            )
            Spacer(modifier = Modifier.height(6.dp))
            SettingsBlock(
                title = "语速  ${"%.2f".format(snapshot.Speed)}x",
                value = snapshot.Speed,
                valueRange = PlaybackPrefs.MinSpeed..PlaybackPrefs.MaxSpeed,
                onValueChange = onSpeedChange,
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        )
        {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
            {
                Icon(
                    imageVector = Icons.Filled.SkipPrevious,
                    contentDescription = "上一个",
                    modifier = Modifier.size(30.dp),
                )
            }

            IconButton(
                onClick = onToggle,
                modifier = Modifier
                    .size(80.dp)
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
                    modifier = Modifier.size(40.dp),
                )
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
            {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = "下一个",
                    modifier = Modifier.size(30.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

/** 词卡底部短提示：读中文 / 英文 / 跟读 · 1/3 */
private fun ShortPlaybackTip(status: String, repeatIndex: Int, repeatCount: Int): String
{
    val tip = when
    {
        status.contains("读中文") -> "读中文"
        status.contains("播放英文") || status.contains("播放中") || status.contains("准备播放") -> "英文"
        status.contains("跟读") -> "跟读"
        status.contains("暂停") -> "已暂停"
        status.contains("停止") -> "已停止"
        status.contains("词库为空") -> "词库为空"
        status.contains("出错") || status.contains("无法") || status.contains("缺少") -> "出错"
        else -> "就绪"
    }
    return if (repeatIndex > 0 && tip != "就绪" && tip != "词库为空" && tip != "出错")
    {
        "$tip · $repeatIndex/$repeatCount"
    }
    else
    {
        tip
    }
}

@Composable
private fun SoftModeChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
)
{
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier.height(40.dp),
        label = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center)
            {
                Text(label, style = MaterialTheme.typography.labelLarge)
            }
        },
        shape = RoundedCornerShape(SoftRadii.Chip),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        ),
    )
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
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        )
    }
}
