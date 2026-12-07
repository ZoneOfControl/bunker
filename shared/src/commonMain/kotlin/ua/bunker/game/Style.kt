package ua.bunker.game

/**
 * Фірмовий стиль «Укриття №17»: чорно-жовті картки як у коробці «Битви за Бункер»
 * і червоний трафарет «УКРИТТЯ →» як на стінах укриттів. Спільний для Android, Mac і вебу.
 * Кольори у форматі 0xAARRGGBB.
 */
object Style {
    const val INK = 0xFF121110          // чорне поле картки
    const val BG = 0xFF181715           // темний бетон
    const val PANEL = 0xFF22201D
    const val PANEL_HI = 0xFF2B2925
    const val LINE = 0xFF3D3A34
    const val YELLOW = 0xFFF2C230       // «обережно»
    const val BAND = 0xFFF1DC9A         // кремово-жовті смуги на картках
    const val RED = 0xFFD22B20          // трафаретна фарба
    const val PLASTER = 0xFFE8E2D8      // штукатурка
    const val TEXT = 0xFFECE7DD
    const val MUTED = 0xFF9C968B
    const val GOOD = 0xFF8BC34A
    const val BAD = 0xFFE5533F

    /** Колір рамки картки за категорією (як кольорові рамки в коробці). */
    fun frame(cat: String): Long = when (cat) {
        "prof" -> 0xFF2F6DB0
        "bio" -> 0xFF3A9150
        "health" -> 0xFFC8372D
        "hobby" -> 0xFFDB7A1E
        "phobia" -> 0xFF1E8F89
        "bag" -> 0xFF8A6A3C
        "fact" -> 0xFF7B3C8F
        "special" -> YELLOW
        "catastrophe" -> 0xFFB3261E
        "bunker" -> 0xFF6E7B81
        else -> 0xFF6E7B81
    }

    /** Заголовок картки, як на коробці: «ФАКТИ», «БАГАЖ»… */
    fun header(cat: String): String = when (cat) {
        "fact" -> tr("Facts", "Факти", "Факты", "Fakten", "Hechos", "Fatti", "Fatos")
        "catastrophe" -> tr("Catastrophe", "Катастрофа", "Катастрофа", "Katastrophe", "Catástrofe", "Catastrofe", "Catástrofe")
        "bunker" -> tr("Shelter", "Укриття", "Убежище", "Bunker", "Refugio", "Rifugio", "Abrigo")
        else -> categoryName(cat)
    }

    /** Розмір шрифту значення на картці залежно від довжини тексту (частка ширини картки). */
    fun valueScale(text: String): Float = when {
        text.length <= 12 -> 0.105f
        text.length <= 22 -> 0.088f
        text.length <= 36 -> 0.074f
        text.length <= 52 -> 0.064f
        else -> 0.056f
    }
}
