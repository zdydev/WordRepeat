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
        private const val FileName = "words.json"
    }
}

@Serializable
private data class WordFile(
    val Words: List<WordEntity> = emptyList(),
)
