package local.wordrepeat

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import local.wordrepeat.common.PlatformCompat
import local.wordrepeat.ui.WordRepeatAppShell
import local.wordrepeat.ui.theme.WordRepeatTheme

class MainActivity : ComponentActivity()
{
    private val _notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)
        RequestNotificationPermissionIfNeeded()
        enableEdgeToEdge()
        setContent {
            WordRepeatTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                )
                {
                    WordRepeatAppShell()
                }
            }
        }
    }

    private fun RequestNotificationPermissionIfNeeded()
    {
        if (!PlatformCompat.RequiresNotificationPermission())
        {
            return
        }
        if (PlatformCompat.HasPostNotificationsPermission(this))
        {
            return
        }
        _notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
