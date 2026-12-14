package local.wordrepeat.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import local.wordrepeat.common.AudioFiles
import local.wordrepeat.common.results.ApiResult
import local.wordrepeat.common.results.ErrorCodes
import local.wordrepeat.player.PlaybackPrefs
import local.wordrepeat.player.PlaybackSettings
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * 词库备份：zip 内含 words.json + audio/ + 可选 playback.json。
 */
class WordBackup(
    private val _context: Context,
    private val _store: WordStore,
    private val _playback: PlaybackPrefs,
)
{
    private val _json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    suspend fun ExportToUri(uri: Uri): ApiResult<BackupExportSummary> =
        withContext(Dispatchers.IO)
        {
            try
            {
                val words = _store.GetAllAsync()
                val resolver = _context.contentResolver
                resolver.openOutputStream(uri)?.use { output ->
                    ZipOutputStream(BufferedOutputStream(output)).use { zip ->
                        WriteEntry(zip, ManifestName, _json.encodeToString(
                            BackupManifest(
                                Version = FormatVersion,
                                ExportedAt = System.currentTimeMillis(),
                                WordCount = words.size,
                            )
                        ))
                        WriteEntry(zip, WordsName, _json.encodeToString(WordFile(Words = words)))
                        WriteEntry(
                            zip,
                            PlaybackName,
                            _json.encodeToString(BackupPlayback.from(_playback.Snapshot())),
                        )
                        val audioDir = AudioFiles.GetDirectory(_context)
                        for (entity in words)
                        {
                            val source = ResolveAudioFile(entity, audioDir) ?: continue
                            val entryName = "$AudioDirName/${source.name}"
                            zip.putNextEntry(ZipEntry(entryName))
                            FileInputStream(source).use { input -> input.copyTo(zip) }
                            zip.closeEntry()
                        }
                    }
                } ?: return@withContext ApiResult.Fail(ErrorCodes.ValidationError, "无法写入备份文件")

                ApiResult.Success(
                    BackupExportSummary(
                        WordCount = words.size,
                        FileNameHint = SuggestFileName(),
                    ),
                    msg = "已导出 ${words.size} 个词",
                )
            }
            catch (ex: Exception)
            {
                ApiResult.Fail(ErrorCodes.ThirdPartyError, "导出失败：${ex.message}")
            }
        }

    /**
     * @param replaceAll true = 清空后整包恢复；false = 按单词合并
     */
    suspend fun ImportFromUri(uri: Uri, replaceAll: Boolean): ApiResult<BackupImportSummary> =
        withContext(Dispatchers.IO)
        {
            val tempDir = File(_context.cacheDir, "backup_import_${System.currentTimeMillis()}")
            try
            {
                if (tempDir.exists())
                {
                    tempDir.deleteRecursively()
                }
                tempDir.mkdirs()

                val resolver = _context.contentResolver
                resolver.openInputStream(uri)?.use { input ->
                    ZipInputStream(BufferedInputStream(input)).use { zip ->
                        var entry = zip.nextEntry
                        while (entry != null)
                        {
                            if (!entry.isDirectory)
                            {
                                val safeName = entry.name.replace('\\', '/').trimStart('/')
                                if (safeName.contains(".."))
                                {
                                    zip.closeEntry()
                                    entry = zip.nextEntry
                                    continue
                                }
                                val outFile = File(tempDir, safeName)
                                outFile.parentFile?.mkdirs()
                                FileOutputStream(outFile).use { output -> zip.copyTo(output) }
                            }
                            zip.closeEntry()
                            entry = zip.nextEntry
                        }
                    }
                } ?: return@withContext ApiResult.Fail(ErrorCodes.ValidationError, "无法读取备份文件")

                val wordsFile = File(tempDir, WordsName)
                if (!wordsFile.isFile)
                {
                    return@withContext ApiResult.Fail(ErrorCodes.ValidationError, "备份里没有 words.json")
                }
                val wordFile = _json.decodeFromString<WordFile>(wordsFile.readText())
                if (wordFile.Words.isEmpty())
                {
                    return@withContext ApiResult.Fail(ErrorCodes.ValidationError, "备份词库为空")
                }

                val audioDir = AudioFiles.GetDirectory(_context)
                val stagedAudio = File(tempDir, AudioDirName)
                var audioCopied = 0
                if (stagedAudio.isDirectory)
                {
                    stagedAudio.listFiles()?.forEach { file ->
                        if (file.isFile && file.name.endsWith(AudioFiles.Extension, ignoreCase = true))
                        {
                            val target = File(audioDir, file.name)
                            file.copyTo(target, overwrite = true)
                            audioCopied += 1
                        }
                    }
                }

                val remapped = wordFile.Words.map { entity ->
                    val localAudio = runCatching { AudioFiles.GetFile(_context, entity.Word) }.getOrNull()
                    val fromBackupName = File(entity.AudioPath).name
                    val byName = if (fromBackupName.isNotBlank()) File(audioDir, fromBackupName) else null
                    val path = when
                    {
                        localAudio != null && localAudio.isFile -> localAudio.absolutePath
                        byName != null && byName.isFile -> byName.absolutePath
                        else -> entity.AudioPath
                    }
                    entity.copy(AudioPath = path)
                }

                val (added, updated) = if (replaceAll)
                {
                    _store.ReplaceAllAsync(remapped)
                    remapped.size to 0
                }
                else
                {
                    _store.MergeAllAsync(remapped)
                }

                val playbackFile = File(tempDir, PlaybackName)
                var settingsRestored = false
                if (playbackFile.isFile)
                {
                    runCatching {
                        val backup = _json.decodeFromString<BackupPlayback>(playbackFile.readText())
                        backup.ApplyTo(_playback)
                        settingsRestored = true
                    }
                }

                ApiResult.Success(
                    BackupImportSummary(
                        Total = remapped.size,
                        Added = if (replaceAll) remapped.size else added,
                        Updated = if (replaceAll) 0 else updated,
                        AudioCopied = audioCopied,
                        SettingsRestored = settingsRestored,
                        ReplacedAll = replaceAll,
                    ),
                    msg = if (replaceAll)
                    {
                        "已整库恢复 ${remapped.size} 个词"
                    }
                    else
                    {
                        "已合并：新增 $added，更新 $updated"
                    },
                )
            }
            catch (ex: Exception)
            {
                ApiResult.Fail(ErrorCodes.ThirdPartyError, "导入失败：${ex.message}")
            }
            finally
            {
                tempDir.deleteRecursively()
            }
        }

    private fun ResolveAudioFile(entity: WordEntity, audioDir: File): File?
    {
        val direct = File(entity.AudioPath)
        if (direct.isFile)
        {
            return direct
        }
        val byWord = runCatching { AudioFiles.GetFile(_context, entity.Word) }.getOrNull()
        if (byWord != null && byWord.isFile)
        {
            return byWord
        }
        val name = direct.name
        if (name.isNotBlank())
        {
            val sibling = File(audioDir, name)
            if (sibling.isFile)
            {
                return sibling
            }
        }
        return null
    }

    private fun WriteEntry(zip: ZipOutputStream, name: String, text: String)
    {
        zip.putNextEntry(ZipEntry(name))
        zip.write(text.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    companion object
    {
        const val FormatVersion = 1
        const val ManifestName = "manifest.json"
        const val WordsName = "words.json"
        const val PlaybackName = "playback.json"
        const val AudioDirName = "audio"
        const val MimeType = "application/zip"

        fun SuggestFileName(): String
        {
            val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
            return "wordrepeat-backup-$stamp.zip"
        }
    }
}

@Serializable
data class BackupManifest(
    val Version: Int = 1,
    val ExportedAt: Long = 0L,
    val WordCount: Int = 0,
)

@Serializable
data class BackupPlayback(
    val Shuffle: Boolean = false,
    val GapMs: Int = PlaybackPrefs.DefaultGapMs,
    val Speed: Float = PlaybackPrefs.DefaultSpeed,
    val RepeatCount: Int = PlaybackPrefs.DefaultRepeatCount,
    val SpeakMeaning: Boolean = true,
    val ChineseFirst: Boolean = false,
)
{
    fun ApplyTo(prefs: PlaybackPrefs)
    {
        prefs.Shuffle = Shuffle
        prefs.GapMs = GapMs
        prefs.Speed = Speed
        prefs.RepeatCount = RepeatCount
        prefs.SpeakMeaning = SpeakMeaning
        prefs.ChineseFirst = ChineseFirst
    }

    companion object
    {
        fun from(settings: PlaybackSettings): BackupPlayback
        {
            return BackupPlayback(
                Shuffle = settings.Shuffle,
                GapMs = settings.GapMs,
                Speed = settings.Speed,
                RepeatCount = settings.RepeatCount,
                SpeakMeaning = settings.SpeakMeaning,
                ChineseFirst = settings.ChineseFirst,
            )
        }
    }
}

data class BackupExportSummary(
    val WordCount: Int,
    val FileNameHint: String,
)

data class BackupImportSummary(
    val Total: Int,
    val Added: Int,
    val Updated: Int,
    val AudioCopied: Int,
    val SettingsRestored: Boolean,
    val ReplacedAll: Boolean,
)
