package ua.bunker.game

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Доступ до Firebase Realtime Database через REST API. */
class Repo(rawBase: String) {
    val base: String = normalizeServer(rawBase)
    private val json = "application/json; charset=utf-8".toMediaType()

    private fun url(path: String) = "$base/$path.json"

    suspend fun getRoom(code: String): Room? = withContext(Dispatchers.IO) {
        val body = call(Request.Builder().url(url("rooms/$code")).get().build())
        if (body.isBlank() || body.trim() == "null") null else parseRoom(code, parseJsonObject(body))
    }

    suspend fun patchRoom(code: String, patch: Map<String, Any?>) = withContext(Dispatchers.IO) {
        val b = toJson(patch).toString().toRequestBody(json)
        call(Request.Builder().url(url("rooms/$code")).patch(b).build())
        Unit
    }

    suspend fun putRoom(code: String, value: Map<String, Any?>) = withContext(Dispatchers.IO) {
        val b = toJson(value).toString().toRequestBody(json)
        call(Request.Builder().url(url("rooms/$code")).put(b).build())
        Unit
    }

    /** Відгук гравця: додається новим записом у feedback/ (прочитати можна лише в консолі Firebase). */
    suspend fun postFeedback(value: Map<String, Any?>) = withContext(Dispatchers.IO) {
        val b = toJson(value).toString().toRequestBody(json)
        call(Request.Builder().url(url("feedback")).post(b).build())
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
                    401, 403 -> tr("The server denied access. Check the Rules in Firebase.", "Сервер заборонив доступ. Перевір правила (Rules) у Firebase.", "Сервер запретил доступ. Проверь правила (Rules) в Firebase.", "Der Server hat den Zugriff verweigert. Prüfe die Regeln (Rules) in Firebase.", "El servidor denegó el acceso. Revisa las reglas (Rules) en Firebase.", "Il server ha negato l'accesso. Controlla le regole (Rules) in Firebase.", "O servidor negou o acesso. Confira as regras (Rules) no Firebase.")
                    404 -> tr("Server not found. Check the database address.", "Сервер не знайдено. Перевір адресу бази.", "Сервер не найден. Проверь адрес базы.", "Server nicht gefunden. Prüfe die Datenbankadresse.", "No se encontró el servidor. Revisa la dirección de la base.", "Server non trovato. Controlla l'indirizzo del database.", "Servidor não encontrado. Confira o endereço do banco.")
                    else -> tr("Server error ${r.code}", "Помилка сервера ${r.code}", "Ошибка сервера ${r.code}", "Serverfehler ${r.code}", "Error del servidor ${r.code}", "Errore del server ${r.code}", "Erro do servidor ${r.code}")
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
