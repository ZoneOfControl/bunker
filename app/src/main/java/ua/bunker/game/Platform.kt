package ua.bunker.game

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Те, що відрізняється між Android і Mac. Решта коду спільна. */
interface Platform {
    val versionCode: Int
    val versionName: String
    /** Адреса Firebase, вшита при збірці (може бути порожньою). */
    val defaultServer: String
    /** Ключ у version.json з посиланням на файл оновлення для цієї платформи. */
    val updateKey: String
    /** Підпис кнопки оновлення. */
    val updateLabel: String

    fun load(key: String): String?
    fun save(key: String, value: String?)

    /** Поділитися запрошенням. Повертає повідомлення для гравця або null. */
    fun share(text: String): String?

    /** Короткий звуковий сигнал події. */
    fun sound(s: Sound) {}

    /** Чи є на пристрої вібрація (на Mac — ні). */
    val canVibrate: Boolean get() = false

    /** Коротка вібрація події. */
    fun vibrate(s: Sound) {}

    /** Чи шукати оновлення самостійно (у версії з Google Play — ні, оновлює Play). */
    val selfUpdate: Boolean get() = true
    /** Подія для аналітики («створив кімнату», «почав партію»…). На Mac і без Firebase — нічого. */
    fun track(event: String, params: Map<String, Any> = emptyMap()) {}

    /** Чи можна просити оцінку в Google Play (лише версія з Play). */
    val playReview: Boolean get() = false

    /** Магазин платних розширень — лише Android-версія з Google Play; на Mac і в APK — null. */
    val store: Store? get() = null

    /** Встановити оновлення. Повертає текст помилки або null. */
    suspend fun install(info: UpdateInfo, progress: (Float) -> Unit): String?
}

/**
 * Покупки розширень ([Packs]). Значення — стан Compose: екран оновлюється сам.
 * Реалізація для Google Play — PlayStore.kt (лише Android).
 */
interface Store {
    /** Куплені товари (productId з [CardPack.productId]). */
    val owned: Set<String>
    /** Повідомлення для гравця («Оплата ще обробляється», помилка Google Play…) або null. */
    val message: String?
    /** Ціна товару, як її показує Google Play («49,99 грн»), або null, поки не завантажилась. */
    fun price(productId: String): String?
    fun buy(productId: String)
    /** Перечитати покупки з Google Play (кнопка «Відновити покупки»). */
    fun restore()
}

data class UpdateInfo(val versionCode: Int, val versionName: String, val url: String, val notes: String)

/** Перевірка оновлень: читає version.json з GitHub. */
object UpdateCheck {
    const val VERSION_URL = "https://raw.githubusercontent.com/ZoneOfControl/bunker/main/update/version.json"

    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun check(pf: Platform): UpdateInfo? = withContext(Dispatchers.IO) {
        val req = Request.Builder().url("$VERSION_URL?t=${System.currentTimeMillis() / 60000}")
            .header("Cache-Control", "no-cache").build()
        client.newCall(req).execute().use { r ->
            if (!r.isSuccessful) return@withContext null
            val o = JSONObject(r.body?.string() ?: return@withContext null)
            val info = UpdateInfo(
                versionCode = o.optInt("versionCode", 0),
                versionName = o.optString("versionName", ""),
                url = o.optString(pf.updateKey, ""),
                notes = o.optString("notes", ""),
            )
            if (info.versionCode > pf.versionCode && info.url.isNotBlank()) info else null
        }
    }
}
