package ua.bunker.game.web

import kotlinx.browser.window
import kotlinx.coroutines.await
import org.w3c.fetch.RequestInit
import ua.bunker.game.Room
import ua.bunker.game.parseJsonObject
import ua.bunker.game.toJson
import kotlin.js.json

/** Firebase Realtime Database через REST — те саме, що Repo.kt, але через fetch браузера. */
class WebRepo(raw: String) {
    val base = normalize(raw)

    private suspend fun call(method: String, path: String, body: String? = null): String {
        val init = RequestInit(method = method, body = body, headers = json("Content-Type" to "application/json"), cache = "no-store".asDynamic())
        val r = try { window.fetch("$base/$path.json", init).await() } catch (e: Throwable) { throw Exception("Немає з'єднання з сервером") }
        val text = r.text().await()
        if (!r.ok) throw Exception(when (r.status.toInt()) {
            401, 403 -> "Сервер заборонив доступ. Перевір правила (Rules) у Firebase."
            404 -> "Сервер не знайдено. Перевір адресу бази."
            else -> "Помилка сервера ${r.status}"
        })
        return text
    }

    /** Сирий JSON кімнати (null, якщо її немає). */
    suspend fun getRaw(code: String): String? = call("GET", "rooms/$code").takeUnless { it.isBlank() || it.trim() == "null" }
    suspend fun getRoom(code: String): Room? = getRaw(code)?.let { ua.bunker.game.parseRoom(code, parseJsonObject(it)) }
    suspend fun patchRoom(code: String, patch: Map<String, Any?>) { call("PATCH", "rooms/$code", toJson(patch).toString()) }
    suspend fun putRoom(code: String, value: Map<String, Any?>) { call("PUT", "rooms/$code", toJson(value).toString()) }
    suspend fun deleteRoom(code: String) { call("DELETE", "rooms/$code") }

    companion object {
        fun normalize(s: String): String {
            var x = s.trim().trimEnd('/')
            if (x.isEmpty()) return x
            if (!x.startsWith("http://") && !x.startsWith("https://")) x = "https://$x"
            return x
        }
    }
}
