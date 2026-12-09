package ua.bunker.game.web

import ua.bunker.game.*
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
        val r = try { window.fetch("$base/$path.json", init).await() } catch (e: Throwable) { throw Exception("${tr("No connection to the server", "Немає з'єднання з сервером", "Нет соединения с сервером", "Keine Verbindung zum Server", "No hay conexión con el servidor", "Nessuna connessione al server", "Sem conexão com o servidor")}") }
        val text = r.text().await()
        if (!r.ok) throw Exception(when (r.status.toInt()) {
            401, 403 -> "${tr("The server denied access. Check the Rules in Firebase.", "Сервер заборонив доступ. Перевір правила (Rules) у Firebase.", "Сервер запретил доступ. Проверь правила (Rules) в Firebase.", "Der Server hat den Zugriff verweigert. Prüfe die Regeln (Rules) in Firebase.", "El servidor denegó el acceso. Revisa las reglas (Rules) en Firebase.", "Il server ha negato l'accesso. Controlla le regole (Rules) in Firebase.", "O servidor negou o acesso. Confira as regras (Rules) no Firebase.")}"
            404 -> "${tr("Server not found. Check the database address.", "Сервер не знайдено. Перевір адресу бази.", "Сервер не найден. Проверь адрес базы.", "Server nicht gefunden. Prüfe die Datenbankadresse.", "No se encontró el servidor. Revisa la dirección de la base.", "Server non trovato. Controlla l'indirizzo del database.", "Servidor não encontrado. Confira o endereço do banco.")}"
            else -> "${tr("Server error ${r.status}", "Помилка сервера ${r.status}", "Ошибка сервера ${r.status}", "Serverfehler ${r.status}", "Error del servidor ${r.status}", "Errore del server ${r.status}", "Erro do servidor ${r.status}")}"
        })
        return text
    }

    /** Сирий JSON кімнати (null, якщо її немає). */
    suspend fun getRaw(code: String): String? = call("GET", "rooms/$code").takeUnless { it.isBlank() || it.trim() == "null" }
    suspend fun getRoom(code: String): Room? = getRaw(code)?.let { ua.bunker.game.parseRoom(code, parseJsonObject(it)) }
    suspend fun patchRoom(code: String, patch: Map<String, Any?>) { call("PATCH", "rooms/$code", toJson(patch).toString()) }
    suspend fun putRoom(code: String, value: Map<String, Any?>) { call("PUT", "rooms/$code", toJson(value).toString()) }
    suspend fun deleteRoom(code: String) { call("DELETE", "rooms/$code") }
    /** Відгук гравця: новий запис у feedback/. */
    suspend fun postFeedback(value: Map<String, Any?>) { call("POST", "feedback", toJson(value).toString()) }

    companion object {
        fun normalize(s: String): String {
            var x = s.trim().trimEnd('/')
            if (x.isEmpty()) return x
            if (!x.startsWith("http://") && !x.startsWith("https://")) x = "https://$x"
            return x
        }
    }
}
