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
            val body = FetchJson(normalized)
                ?: return@withContext ApiResult.Fail(ErrorCodes.NetworkError, ErrorMessages.NetworkError)
            if (!body.Succeeded || body.Data.isNullOrBlank())
            {
                return@withContext ApiResult.Fail(
                    body.ResultCode.takeIf { it != ErrorCodes.Success } ?: ErrorCodes.ThirdPartyError,
                    body.ResultMsg.ifBlank { ErrorMessages.ThirdPartyError },
                )
            }
            val meaning = Parse(body.Data!!)
            if (meaning.MeaningZh.isBlank())
            {
                return@withContext ApiResult.Fail(ErrorCodes.NotFound, "未找到中文释义")
            }
            ApiResult.Success(meaning)
        }

    /**
     * 中文 → 英文：优先汉英词典，其次网页释义 / 翻译结果。
     */
    suspend fun TranslateZhToEnAsync(chinese: String): ApiResult<String> =
        withContext(Dispatchers.IO)
        {
            val query = chinese.trim()
            if (query.isEmpty())
            {
                return@withContext ApiResult.Fail(ErrorCodes.InvalidParameter, ErrorMessages.InvalidParameter)
            }
            val body = FetchJson(query)
                ?: return@withContext ApiResult.Fail(ErrorCodes.NetworkError, ErrorMessages.NetworkError)
            if (!body.Succeeded || body.Data.isNullOrBlank())
            {
                return@withContext ApiResult.Fail(
                    body.ResultCode.takeIf { it != ErrorCodes.Success } ?: ErrorCodes.ThirdPartyError,
                    body.ResultMsg.ifBlank { "中译英失败" },
                )
            }
            val root = _json.parseToJsonElement(body.Data!!).jsonObject
            val english = ExtractCe(root)
                .ifBlank { ExtractWebTransEnglish(root) }
                .ifBlank { ExtractFanyi(root) }
            val cleaned = WordText.Normalize(PickEnglishCandidate(english))
            if (cleaned.isEmpty() || WordText.ContainsChinese(cleaned))
            {
                return@withContext ApiResult.Fail(ErrorCodes.NotFound, "没找到对应英文，请直接输入英文词")
            }
            ApiResult.Success(cleaned)
        }

    private fun FetchJson(query: String): ApiResult<String>?
    {
        val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
        val url = "https://dict.youdao.com/jsonapi?q=$encoded"
        val connection = OpenGet(url) ?: return null
        return try
        {
            if (connection.responseCode != HttpURLConnection.HTTP_OK)
            {
                ApiResult.Fail(ErrorCodes.ThirdPartyError, ErrorMessages.ThirdPartyError)
            }
            else
            {
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                ApiResult.Success(body)
            }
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
            for (item in trs.take(MaxSenses))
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
                // 展示/播报只要短义，词性可留一点提示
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
            trans.take(MaxSenses).mapNotNull { item ->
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

    private fun ExtractCe(root: JsonObject): String
    {
        return try
        {
            val wordObj = FirstWordObject(root["ce"]?.jsonObject?.get("word")) ?: return ""
            val trs = wordObj["trs"]?.jsonArray ?: return ""
            val parts = mutableListOf<String>()
            for (item in trs.take(3))
            {
                val obj = item as? JsonObject ?: continue
                val en = TextOf(obj["#text"])
                    .ifBlank { TextOf(obj["text"]) }
                    .ifBlank {
                        val nest = obj["tr"]
                        when (nest)
                        {
                            is JsonArray -> nest.map { TextOf((it as? JsonObject)?.get("#text")) }
                                .firstOrNull { it.isNotBlank() }
                                .orEmpty()
                            is JsonObject -> TextOf(nest["#text"])
                            else -> ""
                        }
                    }
                    .trim()
                if (en.isNotBlank())
                {
                    parts.add(en)
                }
            }
            parts.firstOrNull().orEmpty()
        }
        catch (_: Exception)
        {
            ""
        }
    }

    private fun ExtractWebTransEnglish(root: JsonObject): String
    {
        return try
        {
            val list = root["web_trans"]?.jsonObject?.get("web-translation")?.jsonArray ?: return ""
            val first = list.firstOrNull() as? JsonObject ?: return ""
            // key 有时就是英文；否则取 trans.value
            val key = TextOf(first["key"]).trim()
            if (key.isNotBlank() && !WordText.ContainsChinese(key) && key.any { it.isLetter() })
            {
                return key
            }
            val trans = first["trans"]?.jsonArray ?: return ""
            trans.mapNotNull { item ->
                TextOf((item as? JsonObject)?.get("value")).takeIf { it.isNotBlank() && !WordText.ContainsChinese(it) }
            }.firstOrNull().orEmpty()
        }
        catch (_: Exception)
        {
            ""
        }
    }

    private fun PickEnglishCandidate(raw: String): String
    {
        if (raw.isBlank())
        {
            return ""
        }
        // "test; examine" / "test，examine" → 取第一个英文片段
        val first = raw.split('；', ';', '，', ',', '、', '/', '|')
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() && !WordText.ContainsChinese(it) }
            .orEmpty()
        return first.replace(Regex("(?i)^[a-z]+\\.\\s*"), "").trim()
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

    companion object
    {
        /** 多义时最多保留两个义项，方便展示和朗读 */
        const val MaxSenses = 2
    }
}
