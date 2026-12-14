package local.wordrepeat.receive

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import local.wordrepeat.MainActivity
import local.wordrepeat.R
import local.wordrepeat.WordRepeatApp
import local.wordrepeat.common.PlatformCompat

class LanReceiveService : Service()
{
    private var _server: LanReceiveServer? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int
    {
        when (intent?.action)
        {
            ActionStop ->
            {
                StopServer(clearEnabled = true)
                stopSelf()
                return START_NOT_STICKY
            }
            else ->
            {
                StartServer()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder?
    {
        return null
    }

    override fun onDestroy()
    {
        StopServer(clearEnabled = false)
        super.onDestroy()
    }

    private fun StartServer()
    {
        val app = application as WordRepeatApp
        val prefs = app.LanReceive
        prefs.Enabled = true
        val port = prefs.Port
        val token = prefs.Token
        StopServer(clearEnabled = false)
        val server = LanReceiveServer(port, token, app)
        try
        {
            server.start()
            _server = server
            StartAsForeground(port)
            LanReceiveHub.Publish(running = true, port = port, message = "接收中")
        }
        catch (ex: Exception)
        {
            prefs.Enabled = false
            LanReceiveHub.Publish(running = false, port = port, message = "启动失败：${ex.message}")
            stopSelf()
        }
    }

    private fun StopServer(clearEnabled: Boolean)
    {
        runCatching { _server?.stop() }
        _server = null
        if (clearEnabled)
        {
            WordRepeatApp.Instance.LanReceive.Enabled = false
            LanReceiveHub.Publish(running = false, message = "已关闭")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N)
        {
            stopForeground(STOP_FOREGROUND_REMOVE)
        }
        else
        {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun StartAsForeground(port: Int)
    {
        EnsureChannel()
        val notification = BuildNotification(port)
        if (PlatformCompat.UseForegroundServiceType() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        {
            startForeground(
                NotificationId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        }
        else if (PlatformCompat.UseForegroundServiceType())
        {
            startForeground(NotificationId, notification)
        }
        else
        {
            startForeground(NotificationId, notification)
        }
    }

    private fun BuildNotification(port: Int): Notification
    {
        val launch = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this,
            1,
            Intent(this, LanReceiveService::class.java).setAction(ActionStop),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val ip = LanAddresses.PrimaryIpv4() ?: "本机"
        return NotificationCompat.Builder(this, ChannelId)
            .setSmallIcon(R.drawable.ic_stat_play)
            .setContentTitle("局域网接收划词")
            .setContentText("http://$ip:$port  · 点停止可关闭")
            .setContentIntent(launch)
            .setOngoing(true)
            .addAction(0, "停止", stop)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun EnsureChannel()
    {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O)
        {
            return
        }
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            ChannelId,
            "局域网接收",
            NotificationManager.IMPORTANCE_LOW,
        )
        channel.description = "浏览器划词同步到本机词库"
        manager.createNotificationChannel(channel)
    }

    companion object
    {
        const val ActionStart = "local.wordrepeat.action.LAN_RECEIVE_START"
        const val ActionStop = "local.wordrepeat.action.LAN_RECEIVE_STOP"
        private const val ChannelId = "word_repeat_lan_receive"
        private const val NotificationId = 43

        fun Start(context: Context)
        {
            val intent = Intent(context, LanReceiveService::class.java).setAction(ActionStart)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            {
                context.startForegroundService(intent)
            }
            else
            {
                context.startService(intent)
            }
        }

        fun Stop(context: Context)
        {
            val intent = Intent(context, LanReceiveService::class.java).setAction(ActionStop)
            context.startService(intent)
        }
    }
}
