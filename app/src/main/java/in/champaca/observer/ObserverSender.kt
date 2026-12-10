package in.champaca.observer

import android.content.Context
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object ObserverSender {

    fun send(context: Context, sender: String, body: String, parsed: SmsParser.Result) {
        val endpoint = Prefs.endpoint(context)
        val secret = Prefs.secret(context)

        if (endpoint.isBlank() || secret.isBlank()) {
            Prefs.appendLog(context, "Skipped: endpoint or secret not set")
            return
        }

        try {
            val payload = JSONObject().apply {
                put("text", body)
                put("sender", sender)
                parsed.amount?.let { put("amount", it) }
                parsed.utr?.let { put("utr", it) }
            }
            val raw = payload.toString()
            val signature = hmacHex(secret, raw)

            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("X-Observer-Signature", "sha256=$signature")
                setRequestProperty("User-Agent", "ChampacaObserver/1.0")
            }

            connection.outputStream.use { it.write(raw.toByteArray(Charsets.UTF_8)) }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() } ?: ""
            connection.disconnect()

            val summary = if (code in 200..299) {
                "OK $code amount=${parsed.amount} utr=${parsed.utr ?: "-"}"
            } else {
                "FAIL $code ${response.take(140)}"
            }
            Prefs.appendLog(context, summary)
        } catch (e: Exception) {
            Prefs.appendLog(context, "ERROR ${e.message ?: e.javaClass.simpleName}")
        }
    }

    private fun hmacHex(secret: String, data: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return mac.doFinal(data.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }
}
