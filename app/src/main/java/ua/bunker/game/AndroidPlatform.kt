package ua.bunker.game

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File

/** Тримає [GameViewModel] живим при поворотах екрана. */
class AndroidGame(app: Application) : AndroidViewModel(app) {
    val vm = GameViewModel(AndroidPlatform(app), viewModelScope)
}

class AndroidPlatform(private val app: Application) : Platform {
    private val prefs = app.getSharedPreferences("bunker", Context.MODE_PRIVATE)
    private var downloaded: File? = null

    override val versionCode = BuildConfig.VERSION_CODE
    override val versionName: String = BuildConfig.VERSION_NAME
    override val defaultServer: String = BuildConfig.DEFAULT_SERVER
    override val updateKey = "apk"
    override val updateLabel = "Оновити"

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

    override suspend fun install(info: UpdateInfo, progress: (Float) -> Unit): String? {
        val f = downloaded?.takeIf { it.exists() } ?: Updater.download(app, info, progress).also { downloaded = it }
        return if (Updater.install(app, f)) null
        else "Дозволь «Укриттю» встановлювати додатки (перемикач у налаштуваннях), повернись і натисни «Оновити» ще раз."
    }
}
