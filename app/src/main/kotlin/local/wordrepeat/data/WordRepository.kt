package local.wordrepeat.data

import android.content.Context
import kotlinx.coroutines.flow.StateFlow
import local.wordrepeat.audio.AudioSourceResolver
import local.wordrepeat.audio.MeaningLookup
import local.wordrepeat.common.AudioFiles
import local.wordrepeat.common.WordText
import local.wordrepeat.common.results.ApiResult
import local.wordrepeat.common.results.ErrorCodes
import local.wordrepeat.common.results.ErrorMessages
import java.io.File

class WordRepository(
    private val _store: WordStore,
    private val _audio: AudioSourceResolver,
    private val _meanings: MeaningLookup,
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

    suspend fun AddWordAsync(raw: String): ApiResult<WordEntity>
    {
        val word = WordText.Normalize(raw)
        if (word.isEmpty())
        {
            return ApiResult.Fail(ErrorCodes.ValidationError, "请输入单词或短语")
        }

        val existing = _store.GetByWordAsync(word)
        val audio = _audio.ResolveAsync(word, forceRefresh = existing == null || !File(existing.AudioPath).isFile)
        if (!audio.Succeeded || audio.Data == null)
        {
            return ApiResult.Fail(
                audio.ResultCode.takeIf { it != ErrorCodes.Success } ?: ErrorCodes.ThirdPartyError,
                audio.ResultMsg.ifBlank { "发音下载失败" },
            )
        }

        val meaning = _meanings.LookupAsync(word)
        val meaningZh = meaning.Data?.MeaningZh.orEmpty()
        val phonetic = meaning.Data?.Phonetic.orEmpty()

        val now = System.currentTimeMillis()
        val entity = if (existing == null)
        {
            WordEntity(
                Word = word,
                AudioPath = audio.Data!!.absolutePath,
                AddedAt = now,
                MeaningZh = meaningZh,
                Phonetic = phonetic,
            )
        }
        else
        {
            existing.copy(
                AudioPath = audio.Data!!.absolutePath,
                MeaningZh = meaningZh.ifBlank { existing.MeaningZh },
                Phonetic = phonetic.ifBlank { existing.Phonetic },
            )
        }
        _store.UpsertAsync(entity)
        return ApiResult.Success(entity)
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
            val before = _store.GetByWordAsync(word)
            val result = AddWordAsync(word)
            if (!result.Succeeded)
            {
                failed += 1
                failures.add(word)
                continue
            }
            if (before == null)
            {
                added += 1
            }
            else
            {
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
            return ApiResult.Fail(ErrorCodes.ThirdPartyError, "导入失败", summary)
        }
        return ApiResult.Success(summary)
    }

    suspend fun UpdateDetailsAsync(
        word: String,
        meaningZh: String,
        note: String,
    ): ApiResult<WordEntity>
    {
        val entity = _store.GetByWordAsync(word)
            ?: return ApiResult.Fail(ErrorCodes.NotFound, ErrorMessages.NotFound)
        val next = entity.copy(
            MeaningZh = meaningZh.trim(),
            Note = note.trim(),
        )
        _store.UpsertAsync(next)
        return ApiResult.Success(next)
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

    suspend fun RefreshAudioAndMeaningAsync(word: String): ApiResult<WordEntity>
    {
        val entity = _store.GetByWordAsync(word)
            ?: return ApiResult.Fail(ErrorCodes.NotFound, ErrorMessages.NotFound)

        val audio = _audio.ResolveAsync(word, forceRefresh = true)
        if (!audio.Succeeded || audio.Data == null)
        {
            return ApiResult.Fail(
                audio.ResultCode.takeIf { it != ErrorCodes.Success } ?: ErrorCodes.ThirdPartyError,
                audio.ResultMsg.ifBlank { ErrorMessages.ThirdPartyError },
            )
        }
        val meaning = _meanings.LookupAsync(word)
        val next = entity.copy(
            AudioPath = audio.Data!!.absolutePath,
            MeaningZh = meaning.Data?.MeaningZh?.ifBlank { entity.MeaningZh } ?: entity.MeaningZh,
            Phonetic = meaning.Data?.Phonetic?.ifBlank { entity.Phonetic } ?: entity.Phonetic,
        )
        _store.UpsertAsync(next)
        return ApiResult.Success(next)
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
