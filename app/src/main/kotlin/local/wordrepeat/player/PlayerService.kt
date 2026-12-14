package local.wordrepeat.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat as MediaNotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import local.wordrepeat.MainActivity
import local.wordrepeat.R
import local.wordrepeat.WordRepeatApp
import local.wordrepeat.common.PlatformCompat
import local.wordrepeat.data.WordEntity
import java.io.File

class PlayerService : Service(), AudioManager.OnAudioFocusChangeListener
{
    private val _job = SupervisorJob()
    private val _scope = CoroutineScope(_job + Dispatchers.Main.immediate)
    private val _handler = Handler(Looper.getMainLooper())

    private var _player: MediaPlayer? = null
    private var _session: MediaSessionCompat? = null
    private var _focusRequest: AudioFocusRequest? = null
    private var _audioManager: AudioManager? = null

    private var _words: List<WordEntity> = emptyList()
    private var _currentWord: String = ""
    private var _currentPhonetic: String = ""
    private var _currentMeaningZh: String = ""
    private var _isPlaying: Boolean = false
    private var _shuffle: Boolean = false
    private var _gapMs: Int = PlaybackPrefs.DefaultGapMs
    private var _speed: Float = PlaybackPrefs.DefaultSpeed
    private var _repeatCount: Int = PlaybackPrefs.DefaultRepeatCount
    private var _repeatIndex: Int = 0
    private var _speakMeaning: Boolean = true
    private var _chineseFirst: Boolean = false
    private var _meaningSpokenForCurrentWord: Boolean = false
    private var _awaitingNextWord: Boolean = false
    private var _meaningSpeaker: MeaningSpeaker? = null

    private val _gapRunnable = Runnable {
        if (!_isPlaying)
        {
            return@Runnable
        }
        if (_awaitingNextWord)
        {
            _awaitingNextWord = false
            PlayNext(fromCompletion = true)
        }
        else
        {
            ReplayCurrent()
        }
    }

    override fun onCreate()
    {
        super.onCreate()
        _audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        _meaningSpeaker = MeaningSpeaker(this).also { it.EnsureReady() }
        EnsureChannel()
        _session = MediaSessionCompat(this, "WordRepeat").also { session ->
            session.setCallback(object : MediaSessionCompat.Callback()
            {
                override fun onPlay()
                {
                    StartPlayback()
                }

                override fun onPause()
                {
                    PausePlayback()
                }

                override fun onSkipToNext()
                {
                    PlayNext(fromCompletion = false)
                }

                override fun onSkipToPrevious()
                {
                    PlayPrevious()
                }

                override fun onStop()
                {
                    StopPlayback()
                }
            })
            session.isActive = true
        }
        val prefs = WordRepeatApp.Instance.Prefs.Snapshot()
        _shuffle = prefs.Shuffle
        _gapMs = prefs.GapMs
        _speed = prefs.Speed
        _repeatCount = prefs.RepeatCount
        _speakMeaning = prefs.SpeakMeaning
        _chineseFirst = prefs.ChineseFirst
        Publish()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int
    {
        when (intent?.action)
        {
            ActionPlay ->
            {
                ReloadGlobalPrefs()
                StartPlayback()
            }
            ActionPlayFrom ->
            {
                ReloadGlobalPrefs()
                val startWord = intent.getStringExtra(ExtraStartWord)
                StartPlaybackFrom(startWord)
            }
            ActionPause -> PausePlayback()
            ActionToggle ->
            {
                if (_isPlaying)
                {
                    PausePlayback()
                }
                else
                {
                    ReloadGlobalPrefs()
                    StartPlayback()
                }
            }
            ActionNext -> PlayNext(fromCompletion = false)
            ActionPrevious -> PlayPrevious()
            ActionStop -> StopPlayback()
            ActionApplySettings ->
            {
                _shuffle = intent.getBooleanExtra(ExtraShuffle, _shuffle)
                _gapMs = intent.getIntExtra(ExtraGapMs, _gapMs)
                _speed = intent.getFloatExtra(ExtraSpeed, _speed)
                _repeatCount = intent.getIntExtra(ExtraRepeatCount, _repeatCount)
                    .coerceIn(PlaybackPrefs.MinRepeatCount, PlaybackPrefs.MaxRepeatCount)
                _speakMeaning = intent.getBooleanExtra(ExtraSpeakMeaning, _speakMeaning)
                _chineseFirst = intent.getBooleanExtra(ExtraChineseFirst, _chineseFirst)
                WordRepeatApp.Instance.Prefs.Shuffle = _shuffle
                WordRepeatApp.Instance.Prefs.GapMs = _gapMs
                WordRepeatApp.Instance.Prefs.Speed = _speed
                WordRepeatApp.Instance.Prefs.RepeatCount = _repeatCount
                WordRepeatApp.Instance.Prefs.SpeakMeaning = _speakMeaning
                WordRepeatApp.Instance.Prefs.ChineseFirst = _chineseFirst
                ApplySpeed()
                Publish()
                UpdateNotification()
            }
            ActionRefreshQueue ->
            {
                _scope.launch(Dispatchers.IO) {
                    _words = WordRepeatApp.Instance.Words.GetAllAsync()
                    launch(Dispatchers.Main) {
                        Publish()
                        if (_isPlaying && _currentWord.isBlank())
                        {
                            PlayNext(fromCompletion = false)
                        }
                    }
                }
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
        _handler.removeCallbacks(_gapRunnable)
        _meaningSpeaker?.Shutdown()
        _meaningSpeaker = null
        ReleasePlayer()
        AbandonFocus()
        _session?.release()
        _session = null
        _scope.cancel()
        super.onDestroy()
    }

    override fun onAudioFocusChange(focusChange: Int)
    {
        when (focusChange)
        {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            ->
            {
                PausePlayback()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK ->
            {
                _player?.setVolume(0.3f, 0.3f)
            }
            AudioManager.AUDIOFOCUS_GAIN ->
            {
                _player?.setVolume(1f, 1f)
            }
        }
    }

    private fun ReloadGlobalPrefs()
    {
        val prefs = WordRepeatApp.Instance.Prefs.Snapshot()
        _shuffle = prefs.Shuffle
        _gapMs = prefs.GapMs
        _speed = prefs.Speed
        _repeatCount = prefs.RepeatCount
        _speakMeaning = prefs.SpeakMeaning
        _chineseFirst = prefs.ChineseFirst
        ApplySpeed()
        Publish()
    }

    private fun StartPlayback()
    {
        StartPlaybackFrom(startWord = _currentWord.ifBlank { null })
    }

    private fun StartPlaybackFrom(startWord: String?)
    {
        _handler.removeCallbacks(_gapRunnable)
        _meaningSpeaker?.Stop()
        _awaitingNextWord = false
        _scope.launch(Dispatchers.IO) {
            _words = WordRepeatApp.Instance.Words.GetAllAsync()
            launch(Dispatchers.Main) {
                if (_words.isEmpty())
                {
                    _isPlaying = false
                    Publish(status = "词库为空，先在播放页加词")
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return@launch
                }
                if (!RequestFocus())
                {
                    Publish(status = "无法获取音频焦点")
                    return@launch
                }
                _isPlaying = true
                StartAsForeground()

                val target = startWord?.let { key ->
                    _words.firstOrNull { it.Word.equals(key, ignoreCase = true) }
                }
                if (target != null)
                {
                    PlayWord(target, resetRepeat = true)
                }
                else if (_currentWord.isNotBlank() && _player != null)
                {
                    _player?.start()
                    Publish(status = RepeatStatus("播放英文"))
                    UpdateSessionState(PlaybackStateCompat.STATE_PLAYING)
                    UpdateNotification()
                }
                else
                {
                    PlayNext(fromCompletion = false)
                }
            }
        }
    }

    private fun PausePlayback()
    {
        _handler.removeCallbacks(_gapRunnable)
        _meaningSpeaker?.Stop()
        _player?.pause()
        _isPlaying = false
        Publish(status = "已暂停")
        UpdateSessionState(PlaybackStateCompat.STATE_PAUSED)
        UpdateNotification()
    }

    private fun StopPlayback()
    {
        _handler.removeCallbacks(_gapRunnable)
        _meaningSpeaker?.Stop()
        _isPlaying = false
        _currentWord = ""
        _currentPhonetic = ""
        _currentMeaningZh = ""
        _repeatIndex = 0
        _awaitingNextWord = false
        ReleasePlayer()
        AbandonFocus()
        Publish(status = "已停止")
        UpdateSessionState(PlaybackStateCompat.STATE_STOPPED)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun PlayPrevious()
    {
        _handler.removeCallbacks(_gapRunnable)
        _meaningSpeaker?.Stop()
        _awaitingNextWord = false
        if (_words.isEmpty())
        {
            return
        }
        val index = _words.indexOfFirst { it.Word == _currentWord }
        val previous = if (index <= 0)
        {
            _words.last()
        }
        else
        {
            _words[index - 1]
        }
        PlayWord(previous)
    }

    private fun PlayNext(fromCompletion: Boolean)
    {
        _handler.removeCallbacks(_gapRunnable)
        _meaningSpeaker?.Stop()
        _awaitingNextWord = false
        if (_words.isEmpty())
        {
            _scope.launch(Dispatchers.IO) {
                _words = WordRepeatApp.Instance.Words.GetAllAsync()
                launch(Dispatchers.Main) {
                    if (_words.isEmpty())
                    {
                        StopPlayback()
                    }
                    else
                    {
                        PlayNext(fromCompletion)
                    }
                }
            }
            return
        }

        val next = WordQueuePicker.Next(_words, _shuffle, _currentWord)
        if (next == null)
        {
            StopPlayback()
            return
        }
        PlayWord(next)
    }

    private fun ReplayCurrent()
    {
        val player = _player
        if (player == null || _currentWord.isBlank())
        {
            PlayNext(fromCompletion = true)
            return
        }
        _repeatIndex = (_repeatIndex + 1).coerceAtMost(_repeatCount)
        runCatching {
            player.seekTo(0)
            ApplySpeed(player)
            player.start()
            Publish(status = RepeatStatus("播放中"))
            UpdateSessionState(PlaybackStateCompat.STATE_PLAYING)
            UpdateNotification()
        }.onFailure {
            val entity = _words.firstOrNull { it.Word == _currentWord }
            if (entity != null)
            {
                PlayWord(entity, resetRepeat = false)
            }
            else
            {
                PlayNext(fromCompletion = true)
            }
        }
    }

    private fun PlayWord(entity: WordEntity, resetRepeat: Boolean = true)
    {
        val file = File(entity.AudioPath)
        if (!file.isFile)
        {
            Publish(status = "缺少音频：${entity.Word}")
            _awaitingNextWord = true
            _handler.postDelayed(_gapRunnable, 400L)
            return
        }

        ReleasePlayer()
        _currentWord = entity.Word
        _currentPhonetic = entity.Phonetic
        _currentMeaningZh = MeaningSpeaker.Compact(entity.MeaningZh)
        if (resetRepeat)
        {
            _repeatIndex = 1
            _meaningSpokenForCurrentWord = false
        }

        val meaning = MeaningSpeaker.Simplify(_currentMeaningZh)
        val speakChineseFirst =
            _speakMeaning && _chineseFirst && !_meaningSpokenForCurrentWord && meaning.isNotBlank()
        if (speakChineseFirst && _isPlaying)
        {
            _meaningSpokenForCurrentWord = true
            Publish(status = RepeatStatus("读中文 · $meaning"))
            UpdateSessionState(PlaybackStateCompat.STATE_PLAYING)
            UpdateNotification()
            UpdateSessionMetadata(entity.Word)
            if (resetRepeat)
            {
                _scope.launch(Dispatchers.IO) {
                    WordRepeatApp.Instance.Words.MarkPlayedAsync(entity.Word)
                    _words = WordRepeatApp.Instance.Words.GetAllAsync()
                }
            }
            _meaningSpeaker?.Speak(meaning) {
                _handler.post {
                    if (_isPlaying && _currentWord == entity.Word)
                    {
                        StartEnglishAudio(entity, markPlayed = false)
                    }
                }
            }
            return
        }

        StartEnglishAudio(entity, markPlayed = resetRepeat)
    }

    private fun StartEnglishAudio(entity: WordEntity, markPlayed: Boolean)
    {
        val file = File(entity.AudioPath)
        if (!file.isFile)
        {
            Publish(status = "缺少音频：${entity.Word}")
            _awaitingNextWord = true
            _handler.postDelayed(_gapRunnable, 400L)
            return
        }

        ReleasePlayer()
        try
        {
            val player = MediaPlayer()
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            player.setDataSource(file.absolutePath)
            player.setOnPreparedListener {
                ApplySpeed(player)
                if (_isPlaying)
                {
                    it.start()
                    Publish(status = RepeatStatus("播放英文"))
                    UpdateSessionState(PlaybackStateCompat.STATE_PLAYING)
                    UpdateNotification()
                    UpdateSessionMetadata(entity.Word)
                    if (markPlayed)
                    {
                        _scope.launch(Dispatchers.IO) {
                            WordRepeatApp.Instance.Words.MarkPlayedAsync(entity.Word)
                            _words = WordRepeatApp.Instance.Words.GetAllAsync()
                        }
                    }
                }
            }
            player.setOnCompletionListener {
                OnEnglishPlaybackCompleted()
            }
            player.setOnErrorListener { _, _, _ ->
                Publish(status = "播放出错：${entity.Word}")
                _awaitingNextWord = true
                _handler.postDelayed(_gapRunnable, 600L)
                true
            }
            _player = player
            player.prepareAsync()
            Publish(status = RepeatStatus("准备播放"))
        }
        catch (_: Exception)
        {
            Publish(status = "无法播放：${entity.Word}")
            _awaitingNextWord = true
            _handler.postDelayed(_gapRunnable, 600L)
        }
    }

    private fun OnEnglishPlaybackCompleted()
    {
        UpdateSessionState(PlaybackStateCompat.STATE_PAUSED)
        // 先中后英：中文已在英文前读过，英文后不再重复；先英后中：英文后读中文
        val meaning = MeaningSpeaker.Simplify(_currentMeaningZh)
        val speakAfterEnglish =
            _speakMeaning && !_chineseFirst && meaning.isNotBlank() && _isPlaying
        if (speakAfterEnglish)
        {
            Publish(status = RepeatStatus("读中文 · $meaning"))
            _meaningSpeaker?.Speak(meaning) {
                _handler.post {
                    if (_isPlaying)
                    {
                        ScheduleFollowReadGap()
                    }
                }
            }
        }
        else
        {
            ScheduleFollowReadGap()
        }
    }

    private fun ScheduleFollowReadGap()
    {
        if (_repeatIndex < _repeatCount)
        {
            _awaitingNextWord = false
            Publish(status = RepeatStatus("跟读中"))
            _handler.postDelayed(_gapRunnable, _gapMs.toLong())
        }
        else
        {
            _awaitingNextWord = true
            Publish(status = "跟读中… 即将下一个")
            _handler.postDelayed(_gapRunnable, _gapMs.toLong())
        }
    }

    private fun RepeatStatus(prefix: String): String
    {
        return "$prefix · 第 $_repeatIndex/$_repeatCount 次"
    }

    private fun ApplySpeed(player: MediaPlayer? = _player)
    {
        val mediaPlayer = player ?: return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M)
        {
            return
        }
        runCatching {
            mediaPlayer.playbackParams = mediaPlayer.playbackParams.setSpeed(_speed)
        }
    }

    private fun RequestFocus(): Boolean
    {
        val manager = _audioManager ?: return false
        return if (PlatformCompat.UseAudioFocusRequest())
        {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setOnAudioFocusChangeListener(this)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .build()
            _focusRequest = request
            manager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
        else
        {
            @Suppress("DEPRECATION")
            manager.requestAudioFocus(
                this,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun AbandonFocus()
    {
        val manager = _audioManager ?: return
        if (PlatformCompat.UseAudioFocusRequest())
        {
            val request = _focusRequest
            if (request != null)
            {
                manager.abandonAudioFocusRequest(request)
            }
        }
        else
        {
            @Suppress("DEPRECATION")
            manager.abandonAudioFocus(this)
        }
    }

    private fun StartAsForeground()
    {
        val notification = BuildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
        {
            startForeground(
                NotificationId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        }
        else
        {
            startForeground(NotificationId, notification)
        }
    }

    private fun UpdateNotification()
    {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NotificationId, BuildNotification())
    }

    private fun BuildNotification(): Notification
    {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val playPauseAction = if (_isPlaying)
        {
            NotificationCompat.Action(
                android.R.drawable.ic_media_pause,
                "暂停",
                ServicePending(ActionPause, 1)
            )
        }
        else
        {
            NotificationCompat.Action(
                android.R.drawable.ic_media_play,
                "播放",
                ServicePending(ActionPlay, 2)
            )
        }

        val title = _currentWord.ifBlank { getString(R.string.app_name) }
        val text = if (_isPlaying)
        {
            "第 $_repeatIndex/$_repeatCount 次 · 间隔 ${_gapMs}ms"
        }
        else
        {
            PlayerStateHub.State.value.StatusText
        }

        return NotificationCompat.Builder(this, ChannelId)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_stat_play)
            .setContentIntent(openIntent)
            .setOngoing(_isPlaying)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(
                NotificationCompat.Action(
                    android.R.drawable.ic_media_previous,
                    "上一个",
                    ServicePending(ActionPrevious, 3)
                )
            )
            .addAction(playPauseAction)
            .addAction(
                NotificationCompat.Action(
                    android.R.drawable.ic_media_next,
                    "下一个",
                    ServicePending(ActionNext, 4)
                )
            )
            .setStyle(
                MediaNotificationCompat.MediaStyle()
                    .setMediaSession(_session?.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .build()
    }

    private fun ServicePending(action: String, requestCode: Int): PendingIntent
    {
        val intent = Intent(this, PlayerService::class.java).setAction(action)
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun UpdateSessionState(state: Int)
    {
        val playbackState = PlaybackStateCompat.Builder()
            .setActions(
                PlaybackStateCompat.ACTION_PLAY or
                    PlaybackStateCompat.ACTION_PAUSE or
                    PlaybackStateCompat.ACTION_PLAY_PAUSE or
                    PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                    PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                    PlaybackStateCompat.ACTION_STOP
            )
            .setState(state, PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN, if (_isPlaying) _speed else 0f)
            .build()
        _session?.setPlaybackState(playbackState)
    }

    private fun UpdateSessionMetadata(word: String)
    {
        val metadata = MediaMetadataCompat.Builder()
            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, word)
            .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE, word)
            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, getString(R.string.app_name))
            .build()
        _session?.setMetadata(metadata)
    }

    private fun Publish(status: String? = null)
    {
        PlayerStateHub.Publish(
            PlayerSnapshot(
                IsPlaying = _isPlaying,
                CurrentWord = _currentWord,
                Phonetic = _currentPhonetic,
                MeaningZh = _currentMeaningZh,
                QueueSize = _words.size,
                Shuffle = _shuffle,
                GapMs = _gapMs,
                Speed = _speed,
                RepeatCount = _repeatCount,
                RepeatIndex = _repeatIndex,
                SpeakMeaning = _speakMeaning,
                ChineseFirst = _chineseFirst,
                StatusText = status ?: PlayerStateHub.State.value.StatusText,
            )
        )
    }

    private fun ReleasePlayer()
    {
        _player?.setOnCompletionListener(null)
        _player?.setOnPreparedListener(null)
        _player?.setOnErrorListener(null)
        runCatching { _player?.reset() }
        runCatching { _player?.release() }
        _player = null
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
            "单词播放",
            NotificationManager.IMPORTANCE_LOW
        )
        channel.description = "后台复读播放控制"
        manager.createNotificationChannel(channel)
    }

    companion object
    {
        const val ActionPlay = "local.wordrepeat.action.PLAY"
        const val ActionPlayFrom = "local.wordrepeat.action.PLAY_FROM"
        const val ActionPause = "local.wordrepeat.action.PAUSE"
        const val ActionToggle = "local.wordrepeat.action.TOGGLE"
        const val ActionNext = "local.wordrepeat.action.NEXT"
        const val ActionPrevious = "local.wordrepeat.action.PREVIOUS"
        const val ActionStop = "local.wordrepeat.action.STOP"
        const val ActionApplySettings = "local.wordrepeat.action.APPLY_SETTINGS"
        const val ActionRefreshQueue = "local.wordrepeat.action.REFRESH_QUEUE"

        const val ExtraShuffle = "shuffle"
        const val ExtraGapMs = "gap_ms"
        const val ExtraSpeed = "speed"
        const val ExtraRepeatCount = "repeat_count"
        const val ExtraSpeakMeaning = "speak_meaning"
        const val ExtraChineseFirst = "chinese_first"
        const val ExtraStartWord = "start_word"

        private const val ChannelId = "word_repeat_playback"
        private const val NotificationId = 42

        fun Send(context: android.content.Context, action: String, configure: Intent.() -> Unit = {})
        {
            val intent = Intent(context, PlayerService::class.java).setAction(action)
            intent.configure()
            val needsForeground =
                action == ActionPlay ||
                    action == ActionPlayFrom ||
                    action == ActionToggle
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && needsForeground)
            {
                context.startForegroundService(intent)
            }
            else
            {
                context.startService(intent)
            }
        }
    }
}
