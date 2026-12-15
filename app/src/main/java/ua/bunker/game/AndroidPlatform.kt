package ua.bunker.game

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.net.Uri
import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics

/** Тримає [GameViewModel] живим при поворотах екрана. */
class AndroidGame(app: Application) : AndroidViewModel(app) {
    val vm = GameViewModel(AndroidPlatform(app), viewModelScope)
}

class AndroidPlatform(private val app: Application) : Platform {
    private val prefs = app.getSharedPreferences("bunker", Context.MODE_PRIVATE)

    override val versionCode = BuildConfig.VERSION_CODE
    override val versionName: String = BuildConfig.VERSION_NAME
    override val defaultServer: String = BuildConfig.DEFAULT_SERVER
    override val updateKey = "apk"
    override val selfUpdate: Boolean = BuildConfig.SELF_UPDATE
    override val playReview: Boolean = !BuildConfig.SELF_UPDATE
    override val updateLabel = tr("Download", "Завантажити", "Скачать", "Herunterladen", "Descargar", "Scarica", "Baixar")

    /** Google Play Billing — лише у збірці для Play (-Pplay=true). */
    override val store: Store? by lazy { if (BuildConfig.BILLING) PlayStore(app) { e, p -> track(e, p) } else null }

    override fun load(key: String): String? = prefs.getString(key, null)
    override fun save(key: String, value: String?) {
        prefs.edit().apply { if (value == null) remove(key) else putString(key, value) }.apply()
    }

    /** Firebase Analytics — лише якщо збірку зроблено з google-services.json. */
    private val analytics: FirebaseAnalytics? by lazy {
        if (!BuildConfig.FIREBASE) return@lazy null
        runCatching { if (FirebaseApp.getApps(app).isEmpty()) null else FirebaseAnalytics.getInstance(app) }.getOrNull()
    }
    override fun track(event: String, params: Map<String, Any>) {
        val a = analytics ?: return
        val b = Bundle()
        params.forEach { (k, v) ->
            when (v) {
                is Int -> b.putLong(k, v.toLong())
                is Long -> b.putLong(k, v)
                else -> b.putString(k, v.toString())
            }
        }
        runCatching { a.logEvent(event, b) }
    }

    override fun share(text: String): String? {
        app.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text)
        }, tr("Invite", "Запросити", "Пригласить", "Einladen", "Invitar", "Invita", "Convidar")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return null
    }

    private val tones by lazy { runCatching { android.media.ToneGenerator(android.media.AudioManager.STREAM_NOTIFICATION, 80) }.getOrNull() }
    override fun sound(s: Sound) {
        val (tone, ms) = when (s) {
            Sound.TURN -> android.media.ToneGenerator.TONE_PROP_BEEP to 150
            Sound.VOTE -> android.media.ToneGenerator.TONE_PROP_ACK to 300
            Sound.CARD -> android.media.ToneGenerator.TONE_PROP_BEEP2 to 250
            Sound.EXILE -> android.media.ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD to 600
            Sound.TIMER -> android.media.ToneGenerator.TONE_PROP_PROMPT to 400
        }
        tones?.startTone(tone, ms)
    }

    private val vibrator: android.os.Vibrator? by lazy {
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 31) app.getSystemService(android.os.VibratorManager::class.java)?.defaultVibrator
            else app.getSystemService(android.os.Vibrator::class.java)
        }.getOrNull()
    }
    override val canVibrate: Boolean get() = vibrator?.hasVibrator() == true
    override fun vibrate(s: Sound) {
        val pattern = when (s) {
            Sound.TURN -> longArrayOf(0, 70, 90, 70)
            Sound.VOTE -> longArrayOf(0, 150)
            Sound.EXILE -> longArrayOf(0, 250, 120, 250)
            Sound.TIMER -> longArrayOf(0, 90, 90, 90, 90, 220)
            Sound.CARD -> return // чужі особливі умови — без вібрації, щоб не набридало
        }
        vibrator?.vibrate(android.os.VibrationEffect.createWaveform(pattern, -1))
    }

    /** Без самовстановлення (вимога Play Protect): відкриваємо APK у браузері, далі — системний інсталятор. */
    override suspend fun install(info: UpdateInfo, progress: (Float) -> Unit): String? {
        progress(1f)
        return runCatching {
            app.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.fold({ tr("The new version is downloading. When the file is ready, open it from the notification and tap «Update».", "Завантажується нова версія. Коли файл завантажиться, відкрий його зі сповіщення й натисни «Оновити».", "Загружается новая версия. Когда файл загрузится, открой его из уведомления и нажми «Обновить».", "Die neue Version wird heruntergeladen. Wenn die Datei fertig ist, öffne sie über die Benachrichtigung und tippe auf „Aktualisieren“.", "Se está descargando la nueva versión. Cuando termine, ábrela desde la notificación y pulsa «Actualizar».", "La nuova versione si sta scaricando. Quando il file è pronto, aprilo dalla notifica e tocca «Aggiorna».", "A nova versão está sendo baixada. Quando o arquivo terminar, abra-o pela notificação e toque em «Atualizar».") },
            { tr("Couldn't open the browser. Download it manually: ${info.url}", "Не вдалося відкрити браузер. Завантаж вручну: ${info.url}", "Не удалось открыть браузер. Скачай вручную: ${info.url}", "Browser konnte nicht geöffnet werden. Lade es manuell herunter: ${info.url}", "No se pudo abrir el navegador. Descárgalo a mano: ${info.url}", "Impossibile aprire il browser. Scaricalo a mano: ${info.url}", "Não foi possível abrir o navegador. Baixe manualmente: ${info.url}") })
    }
}
