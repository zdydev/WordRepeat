package local.wordrepeat.common

import android.content.Context
import java.io.File

object AudioFiles
{
    const val DirectoryName = "audio"
    const val Extension = ".mp3"

    fun FileName(word: String): String
    {
        val normalized = WordText.Normalize(word)
        if (normalized.isEmpty())
        {
            return ""
        }
        val safe = StringBuilder()
        for (ch in normalized)
        {
            if (ch.isLetterOrDigit() || ch == '-' || ch == '\'')
            {
                safe.append(ch)
            }
            else
            {
                safe.append('_')
            }
        }
        val name = safe.toString().trim('_')
        if (name.isEmpty())
        {
            return ""
        }
        return name + Extension
    }

    fun GetDirectory(context: Context): File
    {
        val directory = File(context.filesDir, DirectoryName)
        if (!directory.exists())
        {
            directory.mkdirs()
        }
        return directory
    }

    fun GetFile(context: Context, word: String): File
    {
        val name = FileName(word)
        if (name.isEmpty())
        {
            throw IllegalArgumentException("word")
        }
        return File(GetDirectory(context), name)
    }
}
