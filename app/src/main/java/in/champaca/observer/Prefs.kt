package in.champaca.observer

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Prefs {
    private const val FILE = "champaca_observer"
    private const val KEY_ENDPOINT = "endpoint"
    private const val KEY_SECRET = "secret"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_LOG = "log"

    private fun p(context: Context) =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun endpoint(context: Context): String = p(context).getString(KEY_ENDPOINT, "") ?: ""
    fun secret(context: Context): String = p(context).getString(KEY_SECRET, "") ?: ""
    fun enabled(context: Context): Boolean = p(context).getBoolean(KEY_ENABLED, false)
    fun log(context: Context): String = p(context).getString(KEY_LOG, "") ?: ""

    fun save(context: Context, endpoint: String, secret: String, enabled: Boolean) {
        p(context).edit()
            .putString(KEY_ENDPOINT, endpoint.trim())
            .putString(KEY_SECRET, secret.trim())
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }

    fun appendLog(context: Context, line: String) {
        val stamp = SimpleDateFormat("dd MMM HH:mm:ss", Locale.US).format(Date())
        val entry = "$stamp  $line"
        val existing = log(context)
        val merged = if (existing.isBlank()) entry else "$entry\n$existing"
        val trimmed = merged.lines().take(40).joinToString("\n")
        p(context).edit().putString(KEY_LOG, trimmed).apply()
    }
}
