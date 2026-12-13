package local.wordrepeat.ui

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import local.wordrepeat.ui.input.InputScreen
import local.wordrepeat.ui.library.LibraryScreen
import local.wordrepeat.ui.player.PlayerScreen

@Composable
fun WordRepeatAppShell()
{
    var tab by rememberSaveable { mutableStateOf(AppTab.Player.name) }
    val current = runCatching { AppTab.valueOf(tab) }.getOrDefault(AppTab.Player)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 0.dp,
                contentColor = MaterialTheme.colorScheme.onSurface,
            )
            {
                AppNavItem(
                    selected = current == AppTab.Input,
                    onClick = { tab = AppTab.Input.name },
                    icon = Icons.Outlined.EditNote,
                    label = "录入",
                )
                AppNavItem(
                    selected = current == AppTab.Library,
                    onClick = { tab = AppTab.Library.name },
                    icon = Icons.AutoMirrored.Outlined.LibraryBooks,
                    label = "词库",
                )
                AppNavItem(
                    selected = current == AppTab.Player,
                    onClick = { tab = AppTab.Player.name },
                    icon = Icons.Outlined.Headphones,
                    label = "播放",
                )
            }
        },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (current)
        {
            AppTab.Input -> InputScreen(modifier = contentModifier)
            AppTab.Library -> LibraryScreen(modifier = contentModifier)
            AppTab.Player -> PlayerScreen(modifier = contentModifier)
        }
    }
}

@Composable
private fun RowScope.AppNavItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
)
{
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(imageVector = icon, contentDescription = label) },
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
}
