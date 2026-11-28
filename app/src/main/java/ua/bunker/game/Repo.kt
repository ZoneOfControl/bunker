package ua.bunker.game

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Доступ до Firebase Realtime Database через REST API. */
class Repo(rawBase: String) {
    val base: String = normalizeServer(rawBase)
    private val json = "application/json; charset=utf-8".toMediaType()

    private fun url(path: String) = "$base/$path.json"

    suspend fun getRoom(code: String): Room? = withContext(Dispatchers.IO) {
        val body = call(Request.Builder().url(url("rooms/$code")).get().build())
        if (body.isBlank() || body.trim() == "null") null else parseRoom(code, JSONObject(body))
    }

    suspend fun patchRoom(code: String, patch: Map<String, Any?>) = withContext(Dispatchers.IO) {
        val b = (toJson(patch) as JSONObject).toString().toRequestBody(json)
        call(Request.Builder().url(url("rooms/$code")).patch(b).build())
        Unit
    }

    suspend fun putRoom(code: String, value: Map<String, Any?>) = withContext(Dispatchers.IO) {
        val b = toJson(value).toString().toRequestBody(json)
        call(Request.Builder().url(url("rooms/$code")).put(b).build())
        Unit
    }

    suspend fun deleteRoom(code: String) = withContext(Dispatchers.IO) {
        call(Request.Builder().url(url("rooms/$code")).delete().build())
        Unit
    }

    private fun call(req: Request): String {
        client.newCall(req).execute().use { r ->
            val text = r.body?.string() ?: ""
            if (!r.isSuccessful) {
                val msg = when (r.code) {
                    401, 403 -> "Сервер заборонив доступ. Перевір правила (Rules) у Firebase."
                    404 -> "Сервер не знайдено. Перевір адресу бази."
                    else -> "Помилка сервера ${r.code}"
                }
                throw IOException(msg)
            }
            return text
        }
    }

    companion object {
        private val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        fun normalizeServer(s: String): String {
            var x = s.trim().trimEnd('/')
            if (x.isEmpty()) return x
            if (!x.startsWith("http://") && !x.startsWith("https://")) x = "https://$x"
            return x
        }
    }
}
