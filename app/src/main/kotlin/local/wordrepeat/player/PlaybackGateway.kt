package local.wordrepeat.player

import android.content.Context

/**
 * 全局播放入口：列表 / 播放页都走这里，统一读 PlaybackPrefs。
 */
object PlaybackGateway
{
    fun PlayFrom(context: Context, word: String? = null)
    {
        PreviewPlayer.Stop()
        PlayerService.Send(context, PlayerService.ActionPlayFrom) {
            if (!word.isNullOrBlank())
            {
                putExtra(PlayerService.ExtraStartWord, word)
            }
        }
    }

    fun Toggle(context: Context)
    {
        PlayerService.Send(context, PlayerService.ActionToggle)
    }
}
