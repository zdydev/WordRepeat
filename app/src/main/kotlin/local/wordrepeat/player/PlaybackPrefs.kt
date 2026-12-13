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

    var RepeatCount: Int
        get() = _prefs.getInt(KeyRepeatCount, DefaultRepeatCount).coerceIn(MinRepeatCount, MaxRepeatCount)
        set(value)
        {
            _prefs.edit().putInt(KeyRepeatCount, value.coerceIn(MinRepeatCount, MaxRepeatCount)).apply()
        }

    /** 是否朗读中文释义（与 ChineseFirst 配合：先英后中 / 先中后英） */
    var SpeakMeaning: Boolean
        get() = _prefs.getBoolean(KeySpeakMeaning, true)
        set(value)
        {
            _prefs.edit().putBoolean(KeySpeakMeaning, value).apply()
        }

    /** true = 每个词先读中文再读英文；false = 先英文，英文后读中文（默认） */
    var ChineseFirst: Boolean
        get() = _prefs.getBoolean(KeyChineseFirst, false)
        set(value)
        {
            _prefs.edit().putBoolean(KeyChineseFirst, value).apply()
        }

    fun Snapshot(): PlaybackSettings
    {
        return PlaybackSettings(
            Shuffle = Shuffle,
            GapMs = GapMs,
            Speed = Speed,
            RepeatCount = RepeatCount,
            SpeakMeaning = SpeakMeaning,
            ChineseFirst = ChineseFirst,
        )
    }

    companion object
    {
        private const val PrefsName = "playback"
        private const val KeyShuffle = "shuffle"
        private const val KeyGapMs = "gap_ms"
        private const val KeySpeed = "speed"
        private const val KeyRepeatCount = "repeat_count"
        private const val KeySpeakMeaning = "speak_meaning"
        private const val KeyChineseFirst = "chinese_first"

        const val DefaultGapMs = 1800
        const val MinGapMs = 800
        const val MaxGapMs = 4000
        const val DefaultSpeed = 0.5f
        const val MinSpeed = 0.5f
        const val MaxSpeed = 1.5f
        const val DefaultRepeatCount = 3
        const val MinRepeatCount = 1
        const val MaxRepeatCount = 10
    }
}

data class PlaybackSettings(
    val Shuffle: Boolean,
    val GapMs: Int,
    val Speed: Float,
    val RepeatCount: Int,
    val SpeakMeaning: Boolean,
    val ChineseFirst: Boolean = false,
)
