package local.wordrepeat.player

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 用系统 TTS 朗读简短中文释义（可先于或后于英文真人音）。
 */
class MeaningSpeaker(
    context: Context,
)
{
    private val _appContext = context.applicationContext
    private var _tts: TextToSpeech? = null
    private var _ready = false
    private var _onDone: (() -> Unit)? = null

    fun EnsureReady()
    {
        if (_tts != null)
        {
            return
        }
        _tts = TextToSpeech(_appContext) { status ->
            _ready = status == TextToSpeech.SUCCESS
            if (_ready)
            {
                val engine = _tts ?: return@TextToSpeech
                val zh = engine.setLanguage(Locale.SIMPLIFIED_CHINESE)
                if (zh == TextToSpeech.LANG_MISSING_DATA || zh == TextToSpeech.LANG_NOT_SUPPORTED)
                {
                    engine.language = Locale.CHINESE
                }
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener()
                {
                    override fun onStart(utteranceId: String?)
                    {
                    }

                    override fun onDone(utteranceId: String?)
                    {
                        val callback = _onDone
                        _onDone = null
                        callback?.invoke()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?)
                    {
                        val callback = _onDone
                        _onDone = null
                        callback?.invoke()
                    }
                })
            }
        }
    }

    fun Speak(text: String, onDone: () -> Unit)
    {
        val speakable = Simplify(text)
        if (speakable.isBlank())
        {
            onDone()
            return
        }
        EnsureReady()
        val engine = _tts
        if (!_ready || engine == null)
        {
            // TTS 还没好：稍等再试一次，最终仍回调，避免卡死播放链
            val finished = AtomicBoolean(false)
            fun finish()
            {
                if (finished.compareAndSet(false, true))
                {
                    onDone()
                }
            }
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(
                {
                    val again = _tts
                    if (_ready && again != null)
                    {
                        _onDone = { finish() }
                        val ok = again.speak(speakable, TextToSpeech.QUEUE_FLUSH, null, UtteranceId)
                        if (ok != TextToSpeech.SUCCESS)
                        {
                            finish()
                        }
                    }
                    else
                    {
                        finish()
                    }
                },
                500L
            )
            return
        }
        _onDone = onDone
        val result = engine.speak(speakable, TextToSpeech.QUEUE_FLUSH, null, UtteranceId)
        if (result != TextToSpeech.SUCCESS)
        {
            _onDone = null
            onDone()
        }
    }

    fun Stop()
    {
        _onDone = null
        runCatching { _tts?.stop() }
    }

    fun Shutdown()
    {
        Stop()
        runCatching { _tts?.shutdown() }
        _tts = null
        _ready = false
    }

    companion object
    {
        private const val UtteranceId = "word_repeat_meaning"

        fun Simplify(raw: String): String
        {
            return Compact(raw, maxSenses = MaxSpeakSenses, maxChars = 48)
        }

        /**
         * 展示 / 朗读用短释义。
         * 例：`A，B;C,D` / `n. A，B；v. C，D` → `A，C`
         * 规则：按分号拆义项，每个义项只取逗号前第一个词，最多两个，用中文逗号连接。
         */
        fun Compact(raw: String, maxSenses: Int = MaxSpeakSenses, maxChars: Int = 64): String
        {
            var text = raw.trim()
            if (text.isEmpty())
            {
                return ""
            }
            text = text
                .replace(Regex("（[^）]*）"), "")
                .replace(Regex("\\([^)]*\\)"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
            val parts = text.split('；', ';')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .mapNotNull { sense ->
                    val cleaned = sense.replace(Regex("(?i)^[a-z]+\\.\\s*"), "").trim()
                    FirstSynonym(cleaned).takeIf { it.isNotEmpty() }
                }
                .take(maxSenses.coerceAtLeast(1))
            return parts.joinToString("，").take(maxChars)
        }

        /** 义项内同义词只取第一个：`测试，试验` → `测试` */
        private fun FirstSynonym(sense: String): String
        {
            return sense.split('，', ',', '、', '/')
                .map { it.trim() }
                .firstOrNull { it.isNotEmpty() }
                .orEmpty()
                .replace(Regex("(?i)^[a-z]+\\.\\s*"), "")
                .trim()
        }

        private const val MaxSpeakSenses = 2
    }
}
