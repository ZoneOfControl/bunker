package ua.bunker.game

/** Мови гри. [code] — те, що зберігається в налаштуваннях; "" там означає «як у системі». */
enum class Lang(val code: String, val native: String) {
    EN("en", "English"),
    UK("uk", "Українська"),
    RU("ru", "Русский"),
    DE("de", "Deutsch"),
    ES("es", "Español"),
    IT("it", "Italiano"),
    PT("pt", "Português"),
    /** Ельфійська «по приколу»: англійський текст тенгваром (див. [Tengwar]). */
    ELF("elf", "Elvish (Tengwar)"),
    ;

    companion object {
        fun of(code: String?): Lang? = code?.lowercase()?.let { c -> entries.firstOrNull { it.code == c } ?: entries.firstOrNull { it != ELF && it.code == c.take(2) } }

        /** Мова системи, якщо вона є в грі, інакше українська. */
        fun system(systemCode: String?): Lang = of(systemCode) ?: UK

        /** Вибір у налаштуваннях ("" — як у системі). */
        fun resolve(code: String?, systemCode: String?): Lang = of(code) ?: system(systemCode)
    }
}

object I18n {
    /** Поточна мова інтерфейсу. Кожна платформа ставить її з налаштувань при старті й при зміні. */
    var lang: Lang = Lang.UK

    /** Ключ налаштування мови (Platform.load/save, localStorage). */
    const val PREF_KEY = "lang"
}

/** Рядок усіма мовами, завжди в цьому порядку: en, uk, ru, de, es, it, pt (як у MoniTool). */
fun tr(en: String, uk: String, ru: String, de: String, es: String, it: String, pt: String): String = when (I18n.lang) {
    Lang.EN -> en
    Lang.UK -> uk
    Lang.RU -> ru
    Lang.DE -> de
    Lang.ES -> es
    Lang.IT -> it
    Lang.PT -> pt
    Lang.ELF -> Tengwar.write(en)
}

/** Українська й російська множина: 1 картка, 2 картки, 5 карток. */
fun slav(n: Int, one: String, few: String, many: String): String {
    val m100 = n % 100; val m10 = n % 10
    return when { m100 in 11..14 -> many; m10 == 1 -> one; m10 in 2..4 -> few; else -> many }
}

/** Множина інших мов: 1 card, 2 cards. */
fun two(n: Int, one: String, other: String) = if (n == 1) one else other

/** Число з потрібною формою слова поточною мовою. */
fun plural(
    n: Int,
    en: Pair<String, String>, uk: Triple<String, String, String>, ru: Triple<String, String, String>,
    de: Pair<String, String>, es: Pair<String, String>, it: Pair<String, String>, pt: Pair<String, String>,
): String = tr(
    two(n, en.first, en.second), slav(n, uk.first, uk.second, uk.third), slav(n, ru.first, ru.second, ru.third),
    two(n, de.first, de.second), two(n, es.first, es.second), two(n, it.first, it.second), two(n, pt.first, pt.second),
)

/** Список через кому поточною мовою (для журналу). */
fun joinNames(items: List<String>) = items.joinToString(", ")
