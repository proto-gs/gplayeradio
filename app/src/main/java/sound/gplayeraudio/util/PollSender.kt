package sound.gplayeraudio.util

import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import sound.gplayeraudio.BuildConfig
object PollSender {

    suspend fun sendPollAnswers(
        q1: String,
        q2: String,
        q3: String,
        q4: String,
        q5: String
    ): String? = withContext(Dispatchers.IO) {
        val url = BuildConfig.POLL_SCRIPT_URL
        if (url.isBlank()) return@withContext "URL опроса не настроен"

        try {
            val jsonBody = JSONObject().apply {
                put("q1", q1.ifBlank { "Пропущено" })
                put("q2", q2.ifBlank { "Пропущено" })
                put("q3", q3.ifBlank { "Пропущено" })
                put("q4", q4.ifBlank { "Пропущено" })
                put("q5", q5.ifBlank { "Пропущено" })
            }.toString()

            HttpClient(Android) {
                followRedirects = false
                install(HttpTimeout) {
                    requestTimeoutMillis = 15_000
                    connectTimeoutMillis = 10_000
                    socketTimeoutMillis = 15_000
                }
            }.use { client ->
                val response = client.post(url) {
                    contentType(ContentType.Application.Json)
                    setBody(jsonBody)
                }

                if (response.status.value in 200..399) {
                    null
                } else {
                    "Код ответа: ${response.status.value}"
                }
            }
        } catch (e: Exception) {
            "${e.javaClass.simpleName}: ${e.message}"
        }
    }
}
