package local.wordrepeat.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class WordStore(
    context: Context,
)
{
    private val _file = File(context.filesDir, FileName)
    private val _json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }
    private val _mutex = Mutex()
    private val _words = MutableStateFlow(Load())

    fun ObserveAll(): StateFlow<List<WordEntity>>
    {
        return _words.asStateFlow()
    }

    suspend fun GetAllAsync(): List<WordEntity> = _mutex.withLock {
        _words.value
    }

    suspend fun GetByWordAsync(word: String): WordEntity? = _mutex.withLock {
        _words.value.firstOrNull { it.Word == word }
    }

    suspend fun UpsertAsync(entity: WordEntity)
    {
        _mutex.withLock {
            val next = _words.value.toMutableList()
            val index = next.indexOfFirst { it.Word == entity.Word }
            if (index >= 0)
            {
                next[index] = entity
            }
            else
            {
                next.add(0, entity)
            }
            Persist(next)
        }
    }

    suspend fun DeleteAsync(word: String)
    {
        _mutex.withLock {
            val next = _words.value.filterNot { it.Word == word }
            Persist(next)
        }
    }

    suspend fun MarkPlayedAsync(word: String, playedAt: Long)
    {
        _mutex.withLock {
            val next = _words.value.map { entity ->
                if (entity.Word == word)
                {
                    entity.copy(
                        PlayCount = entity.PlayCount + 1,
                        LastPlayed = playedAt,
                    )
                }
                else
                {
                    entity
                }
            }
            Persist(next)
        }
    }

    /** 整库替换（重装恢复） */
    suspend fun ReplaceAllAsync(words: List<WordEntity>)
    {
        _mutex.withLock {
            Persist(words.sortedByDescending { it.AddedAt })
        }
    }

    /**
     * 按单词合并：已存在则覆盖元数据（保留较大 PlayCount / 较新 LastPlayed），不存在则追加。
     * @return Pair(added, updated)
     */
    suspend fun MergeAllAsync(words: List<WordEntity>): Pair<Int, Int>
    {
        return _mutex.withLock {
            val map = LinkedHashMap<String, WordEntity>()
            for (existing in _words.value)
            {
                map[existing.Word] = existing
            }
            var added = 0
            var updated = 0
            for (incoming in words)
            {
                val key = incoming.Word
                val old = map[key]
                if (old == null)
                {
                    map[key] = incoming
                    added += 1
                }
                else
                {
                    map[key] = old.copy(
                        AudioPath = incoming.AudioPath.ifBlank { old.AudioPath },
                        AddedAt = minOf(old.AddedAt, incoming.AddedAt),
                        PlayCount = maxOf(old.PlayCount, incoming.PlayCount),
                        LastPlayed = maxOf(old.LastPlayed, incoming.LastPlayed),
                        MeaningZh = incoming.MeaningZh.ifBlank { old.MeaningZh },
                        Phonetic = incoming.Phonetic.ifBlank { old.Phonetic },
                        Note = incoming.Note.ifBlank { old.Note },
                    )
                    updated += 1
                }
            }
            Persist(map.values.sortedByDescending { it.AddedAt })
            added to updated
        }
    }

    private fun Persist(words: List<WordEntity>)
    {
        _words.value = words
        val payload = WordFile(Words = words)
        _file.writeText(_json.encodeToString(payload))
    }

    private fun Load(): List<WordEntity>
    {
        if (!_file.isFile)
        {
            return emptyList()
        }
        return try
        {
            _json.decodeFromString<WordFile>(_file.readText()).Words
                .sortedByDescending { it.AddedAt }
        }
        catch (_: Exception)
        {
            emptyList()
        }
    }

    companion object
    {
        const val FileName = "words.json"
    }
}

@Serializable
data class WordFile(
    val Words: List<WordEntity> = emptyList(),
)
