package ua.bunker.game

/**
 * Ельфійська мова «по приколу»: англійський текст, записаний тенгваром (письмо Толкіна).
 * Літери — у приватній зоні Unicode за таблицею ConScript (CSUR), їх малює шрифт Alcarin Tengwar.
 * Спрощений англійський режим: голосні — значки (техтар) над попередньою приголосною.
 */
object Tengwar {
    private const val TINCO = ''; private const val PARMA = ''; private const val CALMA = ''
    private const val QUESSE = ''; private const val ANDO = ''; private const val UMBAR = ''
    private const val ANGA = ''; private const val UNGWE = ''; private const val THULE = ''
    private const val FORMEN = ''; private const val HARMA = ''; private const val ANTO = ''
    private const val AMPA = ''; private const val NUMEN = ''; private const val MALTA = ''
    private const val NOLDO = ''; private const val ORE = ''; private const val VALA = ''
    private const val ANNA = ''; private const val ROMEN = ''; private const val LAMBE = ''
    private const val SILME = ''; private const val SILME_NUQ = ''; private const val ESSE = ''
    private const val HYARMEN = ''; private const val HWESTA_S = ''
    private const val SHORT_CARRIER = ''; private const val LONG_CARRIER = ''

    private val TEHTA = mapOf('a' to '', 'e' to '', 'i' to '', 'o' to '', 'u' to '', 'y' to '')

    private val cache = HashMap<String, String>()

    fun write(text: String): String = cache.getOrPut(text) { convert(text) }

    private fun isVowel(c: Char?) = c != null && c in "aeiouy"

    private fun convert(src: String): String {
        val s = src.lowercase()
        val out = StringBuilder()
        // чи останній записаний знак — приголосна без голосної над нею
        var free = false
        var i = 0
        fun cons(c: Char) { out.append(c); free = true }
        while (i < s.length) {
            val c = s[i]
            val next = s.getOrNull(i + 1)
            // шаблони ${…} у тексті не трапляються: сюди приходить уже готовий рядок
            if (c in 'a'..'z') {
                if (isVowel(c) && !(c == 'y' && (i == 0 || !s[i - 1].isLetter()) && isVowel(next))) {
                    val t = TEHTA[c]!!
                    if (next == c && c != 'y') { out.append(LONG_CARRIER).append(t); free = false; i += 2; continue }
                    if (free) {
                        // голосна над «с»: силме перевертається, щоб значок помістився
                        if (out.last() == SILME) { out.deleteAt(out.length - 1); out.append(SILME_NUQ) }
                        out.append(t)
                    } else out.append(SHORT_CARRIER).append(t)
                    free = false; i++; continue
                }
                val two = if (next != null) "$c$next" else ""
                val dig = when (two) {
                    "th" -> THULE; "sh" -> HARMA; "ch" -> CALMA; "ng" -> NOLDO; "ph" -> FORMEN
                    "wh" -> HWESTA_S; "ck" -> QUESSE; "dh" -> ANTO
                    else -> null
                }
                if (dig != null) { cons(dig); i += 2; continue }
                when (c) {
                    't' -> cons(TINCO); 'p' -> cons(PARMA); 'd' -> cons(ANDO); 'b' -> cons(UMBAR)
                    'j' -> cons(ANGA); 'g' -> cons(UNGWE); 'f' -> cons(FORMEN); 'v' -> cons(AMPA)
                    'n' -> cons(NUMEN); 'm' -> cons(MALTA); 'w' -> cons(VALA); 'y' -> cons(ANNA)
                    'l' -> cons(LAMBE); 's' -> cons(SILME); 'z' -> cons(ESSE); 'h' -> cons(HYARMEN)
                    'k', 'q' -> cons(QUESSE)
                    'c' -> cons(if (next != null && next in "eiy") SILME else QUESSE)
                    'x' -> { out.append(QUESSE); cons(SILME) }
                    'r' -> cons(if (isVowel(next)) ROMEN else ORE)
                    else -> { out.append(c); free = false }
                }
                i++; continue
            }
            free = false
            out.append(
                when (c) {
                    '.' -> ''
                    ',' -> ''
                    else -> src[i]
                },
            )
            i++
        }
        return out.toString()
    }
}
