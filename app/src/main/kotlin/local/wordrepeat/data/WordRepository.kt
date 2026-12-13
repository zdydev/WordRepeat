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
import local.wordrepeat.player.MeaningSpeaker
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

    suspend fun AddWordAsync(raw: String): ApiResult<AddWordOutcome>
    {
        val draft = raw.trim()
        if (draft.isEmpty())
        {
            return ApiResult.Fail(ErrorCodes.ValidationError, "请输入单词、短语或中文")
        }

        var translatedFrom: String? = null
        val word = if (WordText.ContainsChinese(draft))
        {
            val translated = _meanings.TranslateZhToEnAsync(draft)
            if (!translated.Succeeded || translated.Data.isNullOrBlank())
            {
                return ApiResult.Fail(
                    translated.ResultCode.takeIf { it != ErrorCodes.Success } ?: ErrorCodes.NotFound,
                    translated.ResultMsg.ifBlank { "中文未能译成英文" },
                )
            }
            translatedFrom = draft
            translated.Data!!
        }
        else
        {
            WordText.Normalize(draft)
        }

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
        val meaningZh = MeaningSpeaker.Compact(
            meaning.Data?.MeaningZh.orEmpty().ifBlank { translatedFrom.orEmpty() }
        )
        val phonetic = meaning.Data?.Phonetic.orEmpty()

        val now = System.currentTimeMillis()
        val wasNew = existing == null
        val entity = if (wasNew)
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
        return ApiResult.Success(
            AddWordOutcome(
                Entity = entity,
                TranslatedFrom = translatedFrom,
                WasNew = wasNew,
            )
        )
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
            val result = AddWordAsync(word)
            if (!result.Succeeded || result.Data == null)
            {
                failed += 1
                failures.add(word)
                continue
            }
            if (result.Data!!.WasNew)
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
            MeaningZh = MeaningSpeaker.Compact(meaningZh.trim()).ifBlank { meaningZh.trim() },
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
        val lookedUp = MeaningSpeaker.Compact(meaning.Data?.MeaningZh.orEmpty())
        val next = entity.copy(
            AudioPath = audio.Data!!.absolutePath,
            MeaningZh = lookedUp.ifBlank { MeaningSpeaker.Compact(entity.MeaningZh) },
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

data class AddWordOutcome(
    val Entity: WordEntity,
    val TranslatedFrom: String? = null,
    val WasNew: Boolean = true,
)
