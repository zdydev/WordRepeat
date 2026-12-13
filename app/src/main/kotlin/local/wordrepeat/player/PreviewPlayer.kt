package local.wordrepeat.player

import android.media.AudioAttributes
import android.media.MediaPlayer
import java.io.File

object PreviewPlayer
{
    private var _player: MediaPlayer? = null

    fun Play(path: String)
    {
        if (path.isBlank() || !File(path).isFile)
        {
            return
        }
        Stop()
        runCatching {
            val player = MediaPlayer()
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            player.setDataSource(path)
            player.setOnCompletionListener {
                Stop()
            }
            player.setOnErrorListener { _, _, _ ->
                Stop()
                true
            }
            player.prepare()
            player.start()
            _player = player
        }
    }

    fun Stop()
    {
        runCatching { _player?.stop() }
        runCatching { _player?.release() }
        _player = null
    }
}
