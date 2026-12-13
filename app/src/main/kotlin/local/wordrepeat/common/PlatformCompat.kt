package local.wordrepeat.common

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

object PlatformCompat
{
    fun RequiresNotificationPermission(): Boolean
    {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    }

    fun HasPostNotificationsPermission(context: Context): Boolean
    {
        if (!RequiresNotificationPermission())
        {
            return true
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.POST_NOTIFICATIONS
        )
        return granted == PackageManager.PERMISSION_GRANTED
    }

    fun UseForegroundServiceType(): Boolean
    {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    }

    fun UseAudioFocusRequest(): Boolean
    {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
    }
}
