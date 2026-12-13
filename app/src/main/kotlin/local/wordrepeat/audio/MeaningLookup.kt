package local.wordrepeat.audio

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import local.wordrepeat.common.WordText
import local.wordrepeat.common.results.ApiResult
import local.wordrepeat.common.results.ErrorCodes
import local.wordrepeat.common.results.ErrorMessages
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class WordMeaning(
    val MeaningZh: String,
    val Phonetic: String = "",
)

/**
 * 有道词典公开 jsonapi：拉中文释义 + 美音音标（个人自用）。
 * https://dict.youdao.com/jsonapi?q=agent
 */
class MeaningLookup
{
    private val _json = Json { ignoreUnknownKeys = true }

    suspend fun LookupAsync(word: String): ApiResult<WordMeaning> =
        withContext(Dispatchers.IO)
        {
            val normalized = WordText.Normalize(word)
            if (normalized.isEmpty())
            {
                return@withContext ApiResult.Fail(ErrorCodes.InvalidParameter, ErrorMessages.InvalidParameter)
            }

            val encoded = URLEncoder.encode(normalized, Charsets.UTF_8.name())
            val url = "https://dict.youdao.com/jsonapi?q=$encoded"
            val connection = OpenGet(url)
                ?: return@withContext ApiResult.Fail(ErrorCodes.NetworkError, ErrorMessages.NetworkError)
            try
            {
                if (connection.responseCode != HttpURLConnection.HTTP_OK)
                {
                    return@withContext ApiResult.Fail(ErrorCodes.ThirdPartyError, ErrorMessages.ThirdPartyError)
                }
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val meaning = Parse(body)
                if (meaning.MeaningZh.isBlank())
                {
                    return@withContext ApiResult.Fail(ErrorCodes.NotFound, "未找到中文释义")
                }
                ApiResult.Success(meaning)
            }
            catch (_: Exception)
            {
                ApiResult.Fail(ErrorCodes.NetworkError, ErrorMessages.NetworkError)
            }
            finally
            {
                connection.disconnect()
            }
        }

    private fun Parse(body: String): WordMeaning
    {
        val root = _json.parseToJsonElement(body).jsonObject
        val phonetic = ExtractPhonetic(root)
        val meaning = ExtractEc(root)
            .ifBlank { ExtractWebTrans(root) }
            .ifBlank { ExtractFanyi(root) }
        return WordMeaning(MeaningZh = meaning, Phonetic = phonetic)
    }

    private fun ExtractPhonetic(root: JsonObject): String
    {
        return try
        {
            val wordObj = FirstWordObject(root["simple"]?.jsonObject?.get("word"))
            val us = TextOf(wordObj?.get("usphone")).ifBlank { TextOf(wordObj?.get("phone")) }
            if (us.isBlank()) "" else "/$us/"
        }
        catch (_: Exception)
        {
            ""
        }
    }

    private fun ExtractEc(root: JsonObject): String
    {
        return try
        {
            val wordNode = root["ec"]?.jsonObject?.get("word")
            val wordObj = FirstWordObject(wordNode) ?: return ""
            val trs = wordObj["trs"]?.jsonArray ?: return ""
            val parts = mutableListOf<String>()
            for (item in trs.take(4))
            {
                val obj = item as? JsonObject ?: continue
                val pos = TextOf(obj["pos"]).trim()
                val tran = TextOf(obj["tran"])
                    .ifBlank { FlattenTr(obj["tr"]) }
                    .trim()
                if (tran.isEmpty())
                {
                    continue
                }
                parts.add(if (pos.isNotEmpty()) "$pos $tran" else tran)
            }
            parts.joinToString("；")
        }
        catch (_: Exception)
        {
            ""
        }
    }

    private fun FlattenTr(element: JsonElement?): String
    {
        if (element == null)
        {
            return ""
        }
        return try
        {
            when (element)
            {
                is JsonArray -> element.mapNotNull { FlattenTr(it).takeIf { text -> text.isNotBlank() } }
                    .joinToString("；")
                is JsonObject ->
                {
                    val direct = TextOf(element["tran"]).ifBlank { TextOf(element["#text"]) }
                    if (direct.isNotBlank())
                    {
                        direct
                    }
                    else
                    {
                        val nested = element["l"]?.jsonObject?.get("i")
                        FlattenTr(nested)
                    }
                }
                is JsonPrimitive -> element.contentOrNull.orEmpty()
                else -> ""
            }
        }
        catch (_: Exception)
        {
            ""
        }
    }

    private fun ExtractWebTrans(root: JsonObject): String
    {
        return try
        {
            val list = root["web_trans"]?.jsonObject?.get("web-translation")?.jsonArray ?: return ""
            val first = list.firstOrNull() as? JsonObject ?: return ""
            val trans = first["trans"]?.jsonArray ?: return ""
            trans.take(3).mapNotNull { item ->
                TextOf((item as? JsonObject)?.get("value")).takeIf { it.isNotBlank() }
            }.joinToString("；")
        }
        catch (_: Exception)
        {
            ""
        }
    }

    private fun ExtractFanyi(root: JsonObject): String
    {
        return try
        {
            TextOf(root["fanyi"]?.jsonObject?.get("tran")).trim()
        }
        catch (_: Exception)
        {
            ""
        }
    }

    private fun FirstWordObject(node: JsonElement?): JsonObject?
    {
        return when (node)
        {
            is JsonObject -> node
            is JsonArray -> node.firstOrNull() as? JsonObject
            else -> null
        }
    }

    private fun TextOf(element: JsonElement?): String
    {
        return when (element)
        {
            is JsonPrimitive -> element.contentOrNull.orEmpty()
            is JsonArray -> element.joinToString("") { TextOf(it) }
            else -> ""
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
            connection.setRequestProperty("User-Agent", "WordRepeat/1.0")
            connection
        }
        catch (_: Exception)
        {
            null
        }
    }
}
