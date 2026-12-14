package local.wordrepeat.receive

import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import local.wordrepeat.WordRepeatApp
import local.wordrepeat.player.PlayerService
import java.io.IOException

/**
 * 局域网划词接收：浏览器插件 POST /add。
 */
class LanReceiveServer(
    port: Int,
    private val _token: String,
    private val _app: WordRepeatApp,
) : NanoHTTPD(port)
{
    private val _json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    @Throws(IOException::class)
    override fun start()
    {
        start(SOCKET_READ_TIMEOUT, false)
    }

    override fun serve(session: IHTTPSession): Response
    {
        if (session.method == Method.OPTIONS)
        {
            val cors = newFixedLengthResponse(Response.Status.OK, MIME_PLAINTEXT, "")
            AddCors(cors)
            return cors
        }

        val path = session.uri.substringBefore('?').trimEnd('/').ifEmpty { "/" }
        return when
        {
            session.method == Method.GET && (path == "/health" || path == "/") ->
            {
                JsonOk(
                    HealthResponse(
                        Ok = true,
                        App = "WordRepeat",
                        Message = "ready",
                    )
                )
            }
            session.method == Method.POST && path == "/add" -> HandleAdd(session)
            else -> JsonError(Response.Status.NOT_FOUND, "not found")
        }
    }

    private fun HandleAdd(session: IHTTPSession): Response
    {
        val body = ReadBody(session)
        val payload = runCatching { _json.decodeFromString<AddRequest>(body) }.getOrNull()
        val word = payload?.Word?.trim().orEmpty()
            .ifBlank { session.parms["word"]?.trim().orEmpty() }
        val token = payload?.Token?.trim().orEmpty()
            .ifBlank { BearerToken(session) }
            .ifBlank { session.parms["token"]?.trim().orEmpty() }

        if (token != _token)
        {
            return JsonError(Response.Status.UNAUTHORIZED, "token 无效")
        }
        if (word.isBlank())
        {
            return JsonError(Response.Status.BAD_REQUEST, "缺少 word")
        }

        val result = runBlocking {
            _app.Words.AddWordAsync(word)
        }
        if (!result.Succeeded || result.Data == null)
        {
            return JsonError(
                Response.Status.BAD_REQUEST,
                result.ResultMsg.ifBlank { "添加失败" },
            )
        }

        PlayerService.Send(_app, PlayerService.ActionRefreshQueue)
        val outcome = result.Data!!
        return JsonOk(
            AddResponse(
                Ok = true,
                Word = outcome.Entity.Word,
                WasNew = outcome.WasNew,
                MeaningZh = outcome.Entity.MeaningZh,
                Message = if (outcome.WasNew) "已添加" else "已更新",
            )
        )
    }

    private fun ReadBody(session: IHTTPSession): String
    {
        return try
        {
            val map = HashMap<String, String>()
            session.parseBody(map)
            map["postData"].orEmpty()
        }
        catch (_: Exception)
        {
            ""
        }
    }

    private fun BearerToken(session: IHTTPSession): String
    {
        val header = session.headers["authorization"].orEmpty()
        val prefix = "bearer "
        return if (header.startsWith(prefix, ignoreCase = true))
        {
            header.substring(prefix.length).trim()
        }
        else
        {
            ""
        }
    }

    private fun JsonOk(payload: Any): Response
    {
        val body = when (payload)
        {
            is HealthResponse -> _json.encodeToString(payload)
            is AddResponse -> _json.encodeToString(payload)
            else -> """{"ok":true}"""
        }
        val response = newFixedLengthResponse(Response.Status.OK, "application/json; charset=utf-8", body)
        AddCors(response)
        return response
    }

    private fun JsonError(status: Response.Status, message: String): Response
    {
        val body = _json.encodeToString(ErrorResponse(Ok = false, Message = message))
        val response = newFixedLengthResponse(status, "application/json; charset=utf-8", body)
        AddCors(response)
        return response
    }

    private fun AddCors(response: Response)
    {
        response.addHeader("Access-Control-Allow-Origin", "*")
        response.addHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
        response.addHeader("Access-Control-Allow-Headers", "Content-Type, Authorization")
        response.addHeader("Access-Control-Max-Age", "86400")
    }
}

@Serializable
data class AddRequest(
    @SerialName("word") val Word: String = "",
    @SerialName("token") val Token: String = "",
)

@Serializable
data class AddResponse(
    @SerialName("ok") val Ok: Boolean,
    @SerialName("word") val Word: String,
    @SerialName("wasNew") val WasNew: Boolean,
    @SerialName("meaningZh") val MeaningZh: String = "",
    @SerialName("message") val Message: String = "",
)

@Serializable
data class HealthResponse(
    @SerialName("ok") val Ok: Boolean,
    @SerialName("app") val App: String,
    @SerialName("message") val Message: String,
)

@Serializable
data class ErrorResponse(
    @SerialName("ok") val Ok: Boolean,
    @SerialName("message") val Message: String,
)
