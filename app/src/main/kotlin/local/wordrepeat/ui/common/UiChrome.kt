package local.wordrepeat.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import local.wordrepeat.data.WordEntity
import local.wordrepeat.ui.theme.SoftRadii
import local.wordrepeat.ui.theme.brandCoral
import local.wordrepeat.ui.theme.brandMintSoft

@Composable
fun PageHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    accentTag: String? = null,
    filterLabel: String? = null,
    filterOptions: List<String> = emptyList(),
    onFilterSelected: ((Int) -> Unit)? = null,
    selectedFilterIndex: Int = 0,
)
{
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SoftRadii.Panel))
            .background(brandMintSoft)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    )
    {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        )
        {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (!accentTag.isNullOrBlank())
            {
                Spacer(modifier = Modifier.size(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(SoftRadii.Chip))
                        .background(brandCoral)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
                {
                    Text(
                        text = accentTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            if (filterLabel != null && filterOptions.isNotEmpty() && onFilterSelected != null)
            {
                HeaderFilter(
                    label = filterLabel,
                    options = filterOptions,
                    selectedIndex = selectedFilterIndex,
                    onSelected = onFilterSelected,
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun HeaderFilter(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
)
{
    var expanded by remember { mutableStateOf(false) }
    Box
    {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(SoftRadii.Pill))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .clickable { expanded = true }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        )
        {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.widthIn(min = 148.dp),
            shape = RoundedCornerShape(SoftRadii.Card),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        )
        {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            fontWeight = if (index == selectedIndex) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (index == selectedIndex)
                            {
                                MaterialTheme.colorScheme.primary
                            }
                            else
                            {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelected(index)
                    },
                )
            }
        }
    }
}

@Composable
fun SoftPanel(
    modifier: Modifier = Modifier,
    tonal: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    radius: Dp = SoftRadii.Card,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
)
{
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(radius),
        color = tonal,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    )
    {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun SoftBanner(
    text: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
)
{
    val container = if (isError)
    {
        MaterialTheme.colorScheme.errorContainer
    }
    else
    {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val onContainer = if (isError)
    {
        MaterialTheme.colorScheme.onErrorContainer
    }
    else
    {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SoftRadii.Field))
            .background(container)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    )
    {
        Text(
            text = text,
            color = onContainer,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
fun SoftWordRow(
    word: WordEntity,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    subtitle: String,
    footer: String? = null,
    modifier: Modifier = Modifier,
)
{
    val badge = word.Word.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "·"
    val badgeColor = if (word.MeaningZh.isBlank())
    {
        MaterialTheme.colorScheme.tertiaryContainer
    }
    else
    {
        MaterialTheme.colorScheme.primaryContainer
    }
    val badgeOn = if (word.MeaningZh.isBlank())
    {
        MaterialTheme.colorScheme.onTertiaryContainer
    }
    else
    {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SoftRadii.Card))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .clickable(onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    )
    {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeColor),
            contentAlignment = Alignment.Center,
        )
        {
            Text(
                text = badge,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = badgeOn,
            )
        }
        Column(modifier = Modifier.weight(1f))
        {
            Text(
                text = word.Word,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!footer.isNullOrBlank())
            {
                Text(
                    text = footer,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        IconButton(
            onClick = onPlay,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
        )
        {
            Icon(
                imageVector = Icons.Outlined.VolumeUp,
                contentDescription = "试听",
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
