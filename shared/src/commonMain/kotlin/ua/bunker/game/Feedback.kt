package ua.bunker.game

/** Відгук гравця, що потрапляє в Firebase у вузол feedback/. */
object Feedback {
    const val MAX_TEXT = 2000
    const val MAX_CONTACT = 100

    /** Запис відгуку. [platform] — apk (Android), dmg (Mac) або web. */
    fun entry(text: String, contact: String, name: String, version: String, platform: String, lang: String): Map<String, Any?> = mapOf(
        "text" to text.trim().take(MAX_TEXT),
        "contact" to contact.trim().take(MAX_CONTACT).ifEmpty { null },
        "name" to name.trim().take(20).ifEmpty { null },
        "version" to version,
        "platform" to platform,
        "lang" to lang,
        "at" to mapOf(".sv" to "timestamp"),
    )
}
