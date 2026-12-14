package local.wordrepeat

import android.app.Application
import local.wordrepeat.audio.AudioSourceResolver
import local.wordrepeat.audio.MeaningLookup
import local.wordrepeat.data.WordRepository
import local.wordrepeat.data.WordStore
import local.wordrepeat.player.PlaybackPrefs
import local.wordrepeat.player.PlayerSnapshot
import local.wordrepeat.player.PlayerStateHub
import local.wordrepeat.receive.LanReceivePrefs

class WordRepeatApp : Application()
{
    lateinit var Store: WordStore
        private set

    lateinit var Words: WordRepository
        private set

    lateinit var Audio: AudioSourceResolver
        private set

    lateinit var Meanings: MeaningLookup
        private set

    lateinit var Prefs: PlaybackPrefs
        private set

    lateinit var LanReceive: LanReceivePrefs
        private set

    override fun onCreate()
    {
        super.onCreate()
        Instance = this
        Store = WordStore(this)
        Audio = AudioSourceResolver(this)
        Meanings = MeaningLookup()
        Words = WordRepository(Store, Audio, Meanings, this)
        Prefs = PlaybackPrefs(this)
        LanReceive = LanReceivePrefs(this)
        PlayerStateHub.Publish(
            PlayerSnapshot(
                Shuffle = Prefs.Shuffle,
                GapMs = Prefs.GapMs,
                Speed = Prefs.Speed,
                RepeatCount = Prefs.RepeatCount,
                SpeakMeaning = Prefs.SpeakMeaning,
                ChineseFirst = Prefs.ChineseFirst,
                StatusText = "准备就绪",
            )
        )
    }

    companion object
    {
        lateinit var Instance: WordRepeatApp
            private set
    }
}
