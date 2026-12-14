package local.wordrepeat.ui.player

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import local.wordrepeat.player.PlaybackPrefs
import local.wordrepeat.ui.common.PageHeader
import local.wordrepeat.ui.common.SoftBanner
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
        onDraftChange = viewModel::OnDraftChange,
        onAdd = viewModel::AddCurrent,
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
    onDraftChange: (String) -> Unit,
    onAdd: () -> Unit,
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
    val focusManager = LocalFocusManager.current
    var settingsExpanded by rememberSaveable { mutableStateOf(false) }
    val settingsSummary =
        "重复 ${snapshot.RepeatCount} · 间隔 ${"%.1f".format(snapshot.GapMs / 1000f)}s · ${"%.2f".format(snapshot.Speed)}x"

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
            subtitle = "顶部可快速加词 · 设置可折叠",
            accentTag = "跟读模式",
            modifier = Modifier.align(Alignment.Start),
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        )
        {
            OutlinedTextField(
                value = state.Draft,
                onValueChange = onDraftChange,
                modifier = Modifier.weight(1f),
                enabled = !state.Adding,
                maxLines = 1,
                placeholder = { Text("加词：中文或英文") },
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
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                ),
            )
            Button(
                onClick = {
                    focusManager.clearFocus()
                    onAdd()
                },
                enabled = !state.Adding && state.Draft.isNotBlank(),
                modifier = Modifier.height(56.dp),
                shape = RoundedCornerShape(SoftRadii.Field),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            )
            {
                if (state.Adding)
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
        }

        if (state.AddMessage.isNotBlank())
        {
            Spacer(modifier = Modifier.height(8.dp))
            SoftBanner(text = state.AddMessage, isError = state.AddIsError)
        }

        Spacer(modifier = Modifier.height(14.dp))

        SoftPanel(
            tonal = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            radius = SoftRadii.Hero,
            contentPadding = 20.dp,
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
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = ShortPlaybackTip(snapshot.StatusText, snapshot.RepeatIndex, snapshot.RepeatCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
            SoftModeChip(
                selected = snapshot.SpeakMeaning && !snapshot.ChineseFirst,
                onClick = onEnglishThenChinese,
                label = "先英后中",
                modifier = Modifier.weight(1f),
            )
            SoftModeChip(
                selected = snapshot.SpeakMeaning && snapshot.ChineseFirst,
                onClick = { onChineseFirstChange(true) },
                label = "先中后英",
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        SoftPanel(
            tonal = MaterialTheme.colorScheme.surfaceContainerLowest,
            radius = SoftRadii.Card,
            contentPadding = 12.dp,
        )
        {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(SoftRadii.Chip))
                    .clickable { settingsExpanded = !settingsExpanded }
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            )
            {
                Column(modifier = Modifier.weight(1f))
                {
                    Text(
                        text = "全局设置",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = settingsSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (settingsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (settingsExpanded) "收起" else "展开",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AnimatedVisibility(visible = settingsExpanded)
            {
                Column
                {
                    Spacer(modifier = Modifier.height(8.dp))
                    SoftModeChip(
                        selected = snapshot.SpeakMeaning,
                        onClick = { onSpeakMeaningChange(!snapshot.SpeakMeaning) },
                        label = if (snapshot.SpeakMeaning) "读中文：开" else "读中文：关",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsBlock(
                        title = "每词重复  ${snapshot.RepeatCount} 次",
                        value = snapshot.RepeatCount.toFloat(),
                        valueRange = PlaybackPrefs.MinRepeatCount.toFloat()..PlaybackPrefs.MaxRepeatCount.toFloat(),
                        steps = PlaybackPrefs.MaxRepeatCount - PlaybackPrefs.MinRepeatCount - 1,
                        onValueChange = {
                            onRepeatChange(it.toInt().coerceIn(PlaybackPrefs.MinRepeatCount, PlaybackPrefs.MaxRepeatCount))
                        },
                    )
                    SettingsBlock(
                        title = "跟读间隔  ${"%.1f".format(snapshot.GapMs / 1000f)} 秒",
                        value = snapshot.GapMs.toFloat(),
                        valueRange = PlaybackPrefs.MinGapMs.toFloat()..PlaybackPrefs.MaxGapMs.toFloat(),
                        onValueChange = { onGapChange(it.toInt()) },
                    )
                    SettingsBlock(
                        title = "语速  ${"%.2f".format(snapshot.Speed)}x",
                        value = snapshot.Speed,
                        valueRange = PlaybackPrefs.MinSpeed..PlaybackPrefs.MaxSpeed,
                        onValueChange = onSpeedChange,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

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
        modifier = modifier.height(38.dp),
        label = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center)
            {
                Text(label, style = MaterialTheme.typography.labelMedium)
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
            style = MaterialTheme.typography.bodySmall,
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
