package local.wordrepeat.data

import android.content.Context
import kotlinx.coroutines.flow.StateFlow
import local.wordrepeat.audio.AudioSourceResolver
import local.wordrepeat.common.AudioFiles
import local.wordrepeat.common.WordText
import local.wordrepeat.common.results.ApiResult
import local.wordrepeat.common.results.ErrorCodes
import local.wordrepeat.common.results.ErrorMessages
import java.io.File

class WordRepository(
    private val _store: WordStore,
    private val _audio: AudioSourceResolver,
    private val _context: Context,
)
{
    fun ObserveWords(): StateFlow<List<WordEntity>>
    {
        return _store.ObserveAll()
    }

    suspend fun GetAllAsync(): List<WordEntity>
    {
        return _store.GetAllAsync()
    }

    suspend fun ImportTextAsync(
        raw: String,
        onProgress: (current: Int, total: Int, word: String) -> Unit,
    ): ApiResult<ImportSummary>
    {
        val words = WordText.SplitLines(raw)
        if (words.isEmpty())
        {
            return ApiResult.Fail(ErrorCodes.ValidationError, "没有可导入的单词")
        }

        var added = 0
        var refreshed = 0
        var failed = 0
        val failures = mutableListOf<String>()

        for ((index, word) in words.withIndex())
        {
            onProgress(index + 1, words.size, word)
            val existing = _store.GetByWordAsync(word)
            val force = existing == null || existing.AudioPath.isBlank() || !File(existing.AudioPath).isFile
            val audio = _audio.ResolveAsync(word, forceRefresh = force)
            if (!audio.Succeeded || audio.Data == null)
            {
                failed += 1
                failures.add(word)
                continue
            }
            val now = System.currentTimeMillis()
            if (existing == null)
            {
                _store.UpsertAsync(
                    WordEntity(
                        Word = word,
                        AudioPath = audio.Data!!.absolutePath,
                        AddedAt = now,
                        PlayCount = 0,
                        LastPlayed = 0L,
                    )
                )
                added += 1
            }
            else
            {
                _store.UpsertAsync(existing.copy(AudioPath = audio.Data!!.absolutePath))
                refreshed += 1
            }
        }

        val summary = ImportSummary(
            Total = words.size,
            Added = added,
            Refreshed = refreshed,
            Failed = failed,
            FailedWords = failures,
        )
        if (added == 0 && refreshed == 0)
        {
            return ApiResult.Fail(ErrorCodes.ThirdPartyError, "发音下载失败", summary)
        }
        return ApiResult.Success(summary)
    }

    suspend fun DeleteAsync(word: String): ApiResult<Unit>
    {
        val entity = _store.GetByWordAsync(word)
        if (entity == null)
        {
            return ApiResult.Fail(ErrorCodes.NotFound, ErrorMessages.NotFound)
        }
        _store.DeleteAsync(word)
        val file = File(entity.AudioPath)
        if (file.isFile)
        {
            file.delete()
        }
        else
        {
            val cached = runCatching { AudioFiles.GetFile(_context, word) }.getOrNull()
            cached?.delete()
        }
        return ApiResult.Success(Unit)
    }

    suspend fun RefreshAudioAsync(word: String): ApiResult<File>
    {
        val entity = _store.GetByWordAsync(word)
        if (entity == null)
        {
            return ApiResult.Fail(ErrorCodes.NotFound, ErrorMessages.NotFound)
        }
        val audio = _audio.ResolveAsync(word, forceRefresh = true)
        if (!audio.Succeeded || audio.Data == null)
        {
            return ApiResult.Fail(
                audio.ResultCode.takeIf { it != ErrorCodes.Success } ?: ErrorCodes.ThirdPartyError,
                audio.ResultMsg.ifBlank { ErrorMessages.ThirdPartyError },
            )
        }
        _store.UpsertAsync(entity.copy(AudioPath = audio.Data!!.absolutePath))
        return ApiResult.Success(audio.Data!!)
    }

    suspend fun MarkPlayedAsync(word: String)
    {
        _store.MarkPlayedAsync(word, System.currentTimeMillis())
    }
}

data class ImportSummary(
    val Total: Int,
    val Added: Int,
    val Refreshed: Int,
    val Failed: Int,
    val FailedWords: List<String>,
)
