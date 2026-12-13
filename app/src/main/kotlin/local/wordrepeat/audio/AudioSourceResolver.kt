package local.wordrepeat.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import local.wordrepeat.common.AudioFiles
import local.wordrepeat.common.WordText
import local.wordrepeat.common.results.ApiResult
import local.wordrepeat.common.results.ErrorCodes
import local.wordrepeat.common.results.ErrorMessages
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

class AudioSourceResolver(
    private val _context: Context,
)
{
    private val _json = Json { ignoreUnknownKeys = true }

    suspend fun ResolveAsync(word: String, forceRefresh: Boolean = false): ApiResult<File> =
        withContext(Dispatchers.IO)
        {
            val normalized = WordText.Normalize(word)
            if (normalized.isEmpty())
            {
                return@withContext ApiResult.Fail(ErrorCodes.InvalidParameter, ErrorMessages.InvalidParameter)
            }

            val target = AudioFiles.GetFile(_context, normalized)
            if (!forceRefresh && IsValidCache(target))
            {
                return@withContext ApiResult.Success(target)
            }

            if (forceRefresh && target.exists())
            {
                target.delete()
            }

            val youdao = DownloadYoudao(normalized, target)
            if (youdao.Succeeded)
            {
                return@withContext youdao
            }

            val freeDict = DownloadFreeDictionary(normalized, target)
            if (freeDict.Succeeded)
            {
                return@withContext freeDict
            }

            SynthesizeTtsAsync(normalized, target)
        }

    private fun IsValidCache(file: File): Boolean
    {
        return file.isFile && file.length() >= MinValidBytes
    }

    private fun DownloadYoudao(word: String, target: File): ApiResult<File>
    {
        val encoded = URLEncoder.encode(word, Charsets.UTF_8.name())
        val url = "https://dict.youdao.com/dictvoice?audio=$encoded&type=2"
        return DownloadToFile(url, target, requireAudioContentType = true)
    }

    private fun DownloadFreeDictionary(word: String, target: File): ApiResult<File>
    {
        val encoded = URLEncoder.encode(word, Charsets.UTF_8.name())
        val apiUrl = "https://api.dictionaryapi.dev/api/v2/entries/en/$encoded"
        val connection = OpenGet(apiUrl)
            ?: return ApiResult.Fail(ErrorCodes.NetworkError, ErrorMessages.NetworkError)
        try
        {
            if (connection.responseCode != HttpURLConnection.HTTP_OK)
            {
                return ApiResult.Fail(ErrorCodes.ThirdPartyError, ErrorMessages.ThirdPartyError)
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val audioUrl = ExtractFreeDictionaryAudioUrl(body)
            if (audioUrl.isNullOrBlank())
            {
                return ApiResult.Fail(ErrorCodes.NotFound, "词典未提供音频")
            }
            return DownloadToFile(audioUrl, target, requireAudioContentType = false)
        }
        catch (_: Exception)
        {
            return ApiResult.Fail(ErrorCodes.NetworkError, ErrorMessages.NetworkError)
        }
        finally
        {
            connection.disconnect()
        }
    }

    private fun ExtractFreeDictionaryAudioUrl(body: String): String?
    {
        return try
        {
            val root = _json.parseToJsonElement(body).jsonArray
            for (entry in root)
            {
                val phonetics = entry.jsonObject["phonetics"]?.jsonArray ?: continue
                for (item in phonetics)
                {
                    val audio = item.jsonObject["audio"]?.jsonPrimitive?.content
                    if (!audio.isNullOrBlank())
                    {
                        return audio
                    }
                }
            }
            null
        }
        catch (_: Exception)
        {
            null
        }
    }

    private suspend fun SynthesizeTtsAsync(word: String, target: File): ApiResult<File> =
        suspendCancellableCoroutine { continuation ->
            val finished = AtomicBoolean(false)
            var ttsRef: TextToSpeech? = null

            fun complete(result: ApiResult<File>)
            {
                if (!finished.compareAndSet(false, true))
                {
                    return
                }
                runCatching { ttsRef?.shutdown() }
                if (continuation.isActive)
                {
                    continuation.resume(result)
                }
            }

            val tts = TextToSpeech(_context.applicationContext) { status ->
                val engine = ttsRef
                if (engine == null || status != TextToSpeech.SUCCESS)
                {
                    complete(ApiResult.Fail(ErrorCodes.ThirdPartyError, "TTS 初始化失败"))
                    return@TextToSpeech
                }
                engine.language = Locale.US
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener()
                {
                    override fun onStart(utteranceId: String?)
                    {
                    }

                    override fun onDone(utteranceId: String?)
                    {
                        if (target.isFile && target.length() > 100L)
                        {
                            complete(ApiResult.Success(target))
                        }
                        else
                        {
                            target.delete()
                            complete(ApiResult.Fail(ErrorCodes.FileError, ErrorMessages.FileError))
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?)
                    {
                        target.delete()
                        complete(ApiResult.Fail(ErrorCodes.ThirdPartyError, "TTS 合成失败"))
                    }
                })

                target.parentFile?.mkdirs()
                val params = HashMap<String, String>()
                params[TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID] = UtteranceId
                @Suppress("DEPRECATION")
                val result = engine.synthesizeToFile(word, params, target.absolutePath)
                if (result != TextToSpeech.SUCCESS)
                {
                    complete(ApiResult.Fail(ErrorCodes.ThirdPartyError, "TTS 启动失败"))
                }
            }
            ttsRef = tts

            continuation.invokeOnCancellation {
                runCatching { ttsRef?.stop() }
                runCatching { ttsRef?.shutdown() }
            }
        }

    private fun DownloadToFile(
        url: String,
        target: File,
        requireAudioContentType: Boolean,
    ): ApiResult<File>
    {
        val connection = OpenGet(url)
            ?: return ApiResult.Fail(ErrorCodes.NetworkError, ErrorMessages.NetworkError)
        try
        {
            if (connection.responseCode != HttpURLConnection.HTTP_OK)
            {
                return ApiResult.Fail(ErrorCodes.ThirdPartyError, "下载失败 HTTP ${connection.responseCode}")
            }
            val contentType = connection.contentType.orEmpty().lowercase(Locale.ROOT)
            if (requireAudioContentType &&
                contentType.isNotEmpty() &&
                !contentType.contains("audio") &&
                !contentType.contains("octet-stream") &&
                !contentType.contains("mpeg")
            )
            {
                return ApiResult.Fail(ErrorCodes.ValidationError, "非音频响应")
            }

            target.parentFile?.mkdirs()
            val temp = File(target.parentFile, target.name + ".tmp")
            connection.inputStream.use { input ->
                FileOutputStream(temp).use { output ->
                    input.copyTo(output)
                }
            }
            if (temp.length() < MinValidBytes)
            {
                temp.delete()
                return ApiResult.Fail(ErrorCodes.ValidationError, "音频文件过小，可能无效")
            }
            if (target.exists())
            {
                target.delete()
            }
            if (!temp.renameTo(target))
            {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            return ApiResult.Success(target)
        }
        catch (_: Exception)
        {
            return ApiResult.Fail(ErrorCodes.NetworkError, ErrorMessages.NetworkError)
        }
        finally
        {
            connection.disconnect()
        }
    }

    private fun OpenGet(url: String): HttpURLConnection?
    {
        return try
        {
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 12000
            connection.readTimeout = 20000
            connection.instanceFollowRedirects = true
            connection
        }
        catch (_: Exception)
        {
            null
        }
    }

    companion object
    {
        const val MinValidBytes = 1024L
        private const val UtteranceId = "word_repeat"
    }
}
