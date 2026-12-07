package ua.bunker.game

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.net.Uri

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
    override val updateLabel = "Завантажити"

    override fun load(key: String): String? = prefs.getString(key, null)
    override fun save(key: String, value: String?) {
        prefs.edit().apply { if (value == null) remove(key) else putString(key, value) }.apply()
    }

    override fun share(text: String): String? {
        app.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text)
        }, "Запросити").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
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
        }.fold({ "Завантажується нова версія. Коли файл завантажиться, відкрий його зі сповіщення й натисни «Оновити»." },
            { "Не вдалося відкрити браузер. Завантаж вручну: ${info.url}" })
    }
}
