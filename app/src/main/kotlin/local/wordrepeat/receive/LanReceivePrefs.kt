package local.wordrepeat.receive

import android.content.Context
import java.util.UUID

class LanReceivePrefs(
    context: Context,
)
{
    private val _prefs = context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)

    var Enabled: Boolean
        get() = _prefs.getBoolean(KeyEnabled, false)
        set(value)
        {
            _prefs.edit().putBoolean(KeyEnabled, value).apply()
        }

    var Port: Int
        get() = _prefs.getInt(KeyPort, DefaultPort).coerceIn(MinPort, MaxPort)
        set(value)
        {
            _prefs.edit().putInt(KeyPort, value.coerceIn(MinPort, MaxPort)).apply()
        }

    var Token: String
        get()
        {
            val existing = _prefs.getString(KeyToken, null)
            if (!existing.isNullOrBlank())
            {
                return existing
            }
            val created = NewToken()
            _prefs.edit().putString(KeyToken, created).apply()
            return created
        }
        set(value)
        {
            _prefs.edit().putString(KeyToken, value).apply()
        }

    fun RotateToken(): String
    {
        val next = NewToken()
        Token = next
        return next
    }

    companion object
    {
        private const val PrefsName = "lan_receive"
        private const val KeyEnabled = "enabled"
        private const val KeyPort = "port"
        private const val KeyToken = "token"

        const val DefaultPort = 8787
        const val MinPort = 1024
        const val MaxPort = 65535

        fun NewToken(): String
        {
            return UUID.randomUUID().toString().replace("-", "").take(16)
        }
    }
}
