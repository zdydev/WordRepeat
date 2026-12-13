package local.wordrepeat.player

import android.content.Context

class PlaybackPrefs(
    context: Context,
)
{
    private val _prefs = context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)

    var Shuffle: Boolean
        get() = _prefs.getBoolean(KeyShuffle, false)
        set(value)
        {
            _prefs.edit().putBoolean(KeyShuffle, value).apply()
        }

    var GapMs: Int
        get() = _prefs.getInt(KeyGapMs, DefaultGapMs).coerceIn(MinGapMs, MaxGapMs)
        set(value)
        {
            _prefs.edit().putInt(KeyGapMs, value.coerceIn(MinGapMs, MaxGapMs)).apply()
        }

    var Speed: Float
        get() = _prefs.getFloat(KeySpeed, DefaultSpeed).coerceIn(MinSpeed, MaxSpeed)
        set(value)
        {
            _prefs.edit().putFloat(KeySpeed, value.coerceIn(MinSpeed, MaxSpeed)).apply()
        }

    fun Snapshot(): PlaybackSettings
    {
        return PlaybackSettings(
            Shuffle = Shuffle,
            GapMs = GapMs,
            Speed = Speed,
        )
    }

    companion object
    {
        private const val PrefsName = "playback"
        private const val KeyShuffle = "shuffle"
        private const val KeyGapMs = "gap_ms"
        private const val KeySpeed = "speed"

        const val DefaultGapMs = 1800
        const val MinGapMs = 800
        const val MaxGapMs = 4000
        const val DefaultSpeed = 1.0f
        const val MinSpeed = 0.75f
        const val MaxSpeed = 1.5f
    }
}

data class PlaybackSettings(
    val Shuffle: Boolean,
    val GapMs: Int,
    val Speed: Float,
)
