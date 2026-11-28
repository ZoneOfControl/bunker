package ua.bunker.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------------- Зовнішність, яку гравець обирає сам ----------------

/** Вибір гравця в лобі. Зберігається в Firebase як рядок "skin,hair,shirt,face". */
data class Look(val skin: Int = 1, val hair: Int = 0, val shirt: Int = 0, val face: Int = 0) {
    fun encode() = "$skin,$hair,$shirt,$face"

    companion object {
        val SKINS = listOf(0xFFFFE0C4, 0xFFF1C27D, 0xFFE0AC69, 0xFFC68642, 0xFF8D5524, 0xFF5C3A1E).map { Color(it) }
        val HAIRS = listOf(0xFF2B1B10, 0xFF6B4226, 0xFFB5651D, 0xFFE8C872, 0xFFC0392B, 0xFF1E1E1E, 0xFF7E57C2, 0xFF26A69A).map { Color(it) }
        val SHIRTS = listOf(0xFFFF9800, 0xFF42A5F5, 0xFF66BB6A, 0xFFEF5350, 0xFFAB47BC, 0xFF26C6DA, 0xFFFFCA28, 0xFF78909C).map { Color(it) }
        val FACES = listOf("Усмішка", "Регіт", "Серйозний", "Здивований", "Хитрун")

        fun decode(s: String?): Look {
            val n = s?.split(",")?.map { it.trim().toIntOrNull() ?: 0 } ?: return Look()
            fun at(i: Int, max: Int) = (n.getOrNull(i) ?: 0).coerceIn(0, max - 1)
            return Look(at(0, SKINS.size), at(1, HAIRS.size), at(2, SHIRTS.size), at(3, FACES.size))
        }

        fun random(rnd: kotlin.random.Random = kotlin.random.Random.Default) =
            Look(rnd.nextInt(SKINS.size), rnd.nextInt(HAIRS.size), rnd.nextInt(SHIRTS.size), rnd.nextInt(FACES.size))
    }
}

// ---------------- Що додається від відкритих карток ----------------

enum class Hat { NONE, MEDIC, HARDHAT, CHEF, HELMET, POLICE, FIRE, CAPTAIN, SPACE, STRAW, BERET, PRIEST }

object AvatarItems {
    /** Предмет у правій руці та головний убір для кожної професії. */
    val professions: Map<String, Pair<String, Hat>> = mapOf(
        "Хірург" to ("🔪" to Hat.MEDIC), "Терапевт" to ("🩺" to Hat.MEDIC), "Медсестра" to ("💉" to Hat.MEDIC),
        "Стоматолог" to ("🦷" to Hat.MEDIC), "Психолог" to ("🛋️" to Hat.NONE), "Фармацевт" to ("💊" to Hat.MEDIC),
        "Ветеринар" to ("🐾" to Hat.MEDIC), "Інженер-електрик" to ("⚡" to Hat.HARDHAT), "Сантехнік" to ("🪠" to Hat.HARDHAT),
        "Будівельник" to ("🧱" to Hat.HARDHAT), "Архітектор" to ("📐" to Hat.HARDHAT), "Механік" to ("🔧" to Hat.HARDHAT),
        "Зварювальник" to ("🔥" to Hat.HARDHAT), "Фермер" to ("🚜" to Hat.STRAW), "Агроном" to ("🌾" to Hat.STRAW),
        "Кухар" to ("🍳" to Hat.CHEF), "Пекар" to ("🥖" to Hat.CHEF), "Мисливець" to ("🦌" to Hat.STRAW),
        "Рибалка" to ("🐟" to Hat.STRAW), "Військовий" to ("🎖️" to Hat.HELMET), "Поліцейський" to ("🚓" to Hat.POLICE),
        "Пожежник" to ("🧯" to Hat.FIRE), "Хімік" to ("⚗️" to Hat.NONE), "Біолог" to ("🔬" to Hat.NONE),
        "Фізик-ядерник" to ("☢️" to Hat.NONE), "Програміст" to ("💻" to Hat.NONE), "Вчитель" to ("📚" to Hat.NONE),
        "Вихователь" to ("🧸" to Hat.NONE), "Священник" to ("✝️" to Hat.PRIEST), "Юрист" to ("⚖️" to Hat.NONE),
        "Бухгалтер" to ("🧮" to Hat.NONE), "Блогер" to ("📱" to Hat.NONE), "Актор" to ("🎭" to Hat.BERET),
        "Музикант" to ("🎷" to Hat.BERET), "Художник" to ("🎨" to Hat.BERET), "Перукар" to ("✂️" to Hat.BERET),
        "Таксист" to ("🚕" to Hat.CAPTAIN), "Пілот" to ("✈️" to Hat.CAPTAIN), "Моряк" to ("⚓" to Hat.CAPTAIN),
        "Геолог" to ("⛏️" to Hat.HARDHAT), "Політик" to ("🎤" to Hat.NONE), "Бариста" to ("☕" to Hat.NONE),
        "Стриптизер" to ("💃" to Hat.NONE), "Офіціант" to ("🍽️" to Hat.NONE), "Двірник" to ("🧹" to Hat.NONE),
        "Тату-майстер" to ("🖋️" to Hat.BERET), "Акушерка" to ("👶" to Hat.MEDIC), "Соціолог" to ("📊" to Hat.NONE),
        "Космонавт" to ("🚀" to Hat.SPACE), "Кондитер" to ("🎂" to Hat.CHEF),
    )

    val hobbies = mapOf(
        "Риболовля" to "🎣", "Полювання" to "🏹", "Садівництво" to "🌱", "Кулінарія" to "🥘", "Шахи" to "♟️",
        "Йога" to "🧘", "Бокс" to "🥊", "Карате" to "🥋", "Стрільба з лука" to "🏹", "Туризм" to "🥾",
        "Альпінізм" to "🧗", "Плавання" to "🏊", "Біг" to "👟", "Малювання" to "🖌️", "Гра на гітарі" to "🎸",
        "Спів" to "🎤", "Танці" to "🕺", "В'язання" to "🧶", "Шиття" to "🪡", "Столярство" to "🪚",
        "Радіоаматорство" to "📻", "Програмування" to "⌨️", "Відеоігри" to "🎮", "Читання фантастики" to "📖",
        "Астрономія" to "🔭", "Фотографія" to "📷", "Пивоваріння" to "🍺", "Магія і фокуси" to "🎩",
        "Стендап" to "🎙️", "Колекціонування монет" to "🪙", "Паркур" to "🤸", "Медитація" to "🕉️",
        "Вивчення мов" to "🗣️", "Виживання в лісі" to "🌲", "Ремонт техніки" to "🛠️", "Бджільництво" to "🐝",
        "Настільні ігри" to "🎲", "Орігамі" to "🦢", "Хімічні досліди" to "🧪",
    )

    val baggage = mapOf(
        "Аптечка" to "🩹", "Мисливська рушниця з 20 набоями" to "🎯", "Ящик тушонки" to "🥫", "Набір інструментів" to "🧰",
        "Ноутбук з енциклопедією" to "💻", "Мішок насіння" to "🌰", "Гітара" to "🎸", "Колода карт" to "🃏",
        "Сокира" to "🪓", "Рація" to "📟", "Сонячна панель" to "🔆", "Палатка" to "⛺", "Спальник" to "🛌",
        "Пляшка віскі" to "🥃", "Кіт" to "🐈", "Собака-вівчарка" to "🐕", "Пара курей" to "🐔", "Протигаз" to "😷",
        "Дозиметр" to "📡", "Бінокль" to "🔭", "Компас і карти" to "🧭", "Ящик мінеральної води" to "💧",
        "Валіза грошей" to "💰", "Золоті злитки" to "🪙", "Блок цигарок" to "🚬", "Біблія" to "📖",
        "Підручник з хірургії" to "📕", "Набір для шиття" to "🧵", "Вудка" to "🎣", "Ліхтарик з батарейками" to "🔦",
        "Генератор" to "🔋", "Квадрокоптер" to "🛸", "Гантелі" to "🏋️", "Плюшевий ведмедик" to "🧸",
        "Набір презервативів" to "🎈", "Мультитул" to "🔩", "Фільтр для води" to "🚰", "Антибіотики" to "💊",
        "Мішок цукру" to "🍬", "Настільна гра «Монополія»" to "🎲",
    )

    val facts = mapOf(
        "Пройшов курси першої допомоги" to "⛑️", "Вміє водити вантажівку" to "🚚", "Знає 5 мов" to "🌍",
        "Колишній ув'язнений" to "⛓️", "Ходить уві сні" to "🌙", "Голосно хропе" to "💤",
        "Має фотографічну пам'ять" to "🧠", "Чемпіон країни з шахів" to "🏆", "Служив у спецназі" to "🪖",
        "Вміє розводити вогонь без сірників" to "🔥", "Пережив авіакатастрофу" to "🛩️",
        "Таємно закоханий в іншого гравця" to "💘", "Боїться залишатися сам" to "🫂",
        "Знає, як зібрати радіоприймач" to "📻", "Був на війні" to "🎖️", "Має 3 дітей, які лишилися на поверхні" to "👨‍👧‍👦",
        "Колишній член секти" to "🕯️", "Вміє гіпнотизувати" to "🌀", "Не їсть м'яса" to "🥦", "Клептоман" to "🫳",
        "Вміє шити рани" to "🪡", "Брехун" to "🤥", "Знає розташування іншого бункера" to "🗺️",
        "Отримав спадщину у 10 млн" to "💎", "Виріс у селі" to "🏡", "Вміє доїти корову" to "🐄",
        "Майстер спорту з плавання" to "🥇", "Агресивний, коли голодний" to "😤", "Розмовляє з рослинами" to "🪴",
        "Колишній депутат" to "🏛️", "Знає азбуку Морзе" to "📶", "Ніколи не хворів" to "💪", "Не вміє читати" to "🙈",
        "Пише вірші" to "✒️", "Вміє полювати з луком" to "🏹", "Колишній шеф-кухар ресторану" to "👨‍🍳",
        "Знає, як очистити воду" to "💧", "Має диплом психотерапевта" to "🎓", "Вміє стригти" to "💈",
        "Пережив 2 катастрофи" to "🍀",
    )

    /** Чого боїться — у «бульбашці думок». Ключ — назва фобії до дужки. */
    val phobias = mapOf(
        "Клаустрофобія" to "📦", "Арахнофобія" to "🕷️", "Ніктофобія" to "🌑", "Гемофобія" to "🩸",
        "Агорафобія" to "🏜️", "Акрофобія" to "🏔️", "Аквафобія" to "🌊", "Соціофобія" to "👥", "Мізофобія" to "🦠",
        "Танатофобія" to "💀", "Трипофобія" to "🧽", "Пірофобія" to "🔥", "Кінофобія" to "🐕", "Фобофобія" to "😱",
        "Номофобія" to "📵", "Гімнофобія" to "🩲", "Ентомофобія" to "🪲", "Ятрофобія" to "👨‍⚕️", "Коулрофобія" to "🤡",
        "Ейсоптрофобія" to "🪞", "Філофобія" to "💔", "Аутофобія" to "🚶", "Ахлуофобія" to "🔇", "Немає фобій" to "😎",
    )

    /** Значок здоров'я. Ключ — назва без «(легка форма)». */
    val health = mapOf(
        "Ідеально здоровий" to "✨", "Астма" to "🫁", "Цукровий діабет" to "🍭", "Гіпертонія" to "❤️‍🔥",
        "Алергія на пил" to "🤧", "Алергія на горіхи" to "🥜", "Короткозорість" to "👓", "Глухота на одне вухо" to "🦻",
        "Мігрені" to "🤕", "Епілепсія" to "⚡", "Безсоння" to "🦉", "Депресія" to "🌧️", "Панічні атаки" to "😰",
        "Ожиріння" to "🍔", "Анорексія" to "🦴", "Сколіоз" to "〰️", "Артрит" to "🦵", "Варикоз" to "🦵",
        "Гастрит" to "🫃", "Виразка шлунка" to "🫃", "Хронічний кашель" to "😮‍💨", "Відсутня ліва рука" to "💪",
        "Протез ноги" to "🦿", "Дальтонізм" to "🌈", "Заїкання" to "💬", "Гемофілія" to "🩸", "Анемія" to "🩸",
        "Камені в нирках" to "🪨", "Шизофренія" to "👥", "Залежність від нікотину" to "🚬", "Алкоголізм" to "🍷",
        "Клаустрофобія" to "📦", "Слабкий імунітет" to "🦠", "Хвороба Паркінсона" to "🫨", "Сліпота" to "🦯",
        "Носій невідомого вірусу" to "☣️",
    )

    fun healthBase(card: String) = card.substringBefore(" (").trim()
    fun phobiaBase(card: String) = card.substringBefore(" (").trim()

    fun hat(prof: String?) = prof?.let { professions[it]?.second } ?: Hat.NONE
    fun tool(prof: String?) = prof?.let { professions[it]?.first ?: "💼" }
    fun hobby(card: String?) = card?.let { hobbies[it] ?: "⭐" }
    fun bag(card: String?) = card?.let { baggage[it] ?: "🎒" }
    fun fact(card: String?) = card?.let { facts[it] ?: "❗" }
    fun phobia(card: String?) = card?.let { phobias[phobiaBase(it)] ?: "😨" }
    fun health(card: String?) = card?.let { health[healthBase(it)] ?: "🩹" }
}

/** Біологія з картки «Чоловік, 34 роки, безплідний». */
data class Bio(val male: Boolean, val age: Int, val pregnant: Boolean) {
    companion object {
        fun parse(s: String?): Bio? {
            if (s == null) return null
            val age = Regex("\\d+").find(s)?.value?.toIntOrNull() ?: 30
            return Bio(male = s.startsWith("Чоловік"), age = age, pregnant = "вагітна" in s)
        }
    }
}

// ---------------- Малювання ----------------

private val Ink = Color(0xFF1B1B1B)

/**
 * Мальований персонаж. Спочатку — лише обрана зовнішність у капюшоні;
 * кожна відкрита картка щось додає: біологія знімає капюшон (зачіска, вік, вагітність),
 * професія — головний убір і інструмент, хобі й багаж — предмети, здоров'я — значок,
 * фобія — «бульбашка думок», факт — медалька на грудях.
 */
@Composable
fun Avatar(look: Look, cards: Map<String, String>, revealed: Set<String>, size: Dp, alive: Boolean = true) {
    fun open(k: String) = if (k in revealed) cards[k] else null
    val bio = Bio.parse(open("bio"))
    val prof = open("prof")
    val health = open("health")?.let { AvatarItems.healthBase(it) }
    val u = size.value / 100f // одна «одиниця» малюнка в dp

    Box(Modifier.size(size).alpha(if (alive) 1f else 0.45f)) {
        Canvas(Modifier.fillMaxSize()) {
            drawCharacter(look, bio, AvatarItems.hat(prof), health, open("phobia") != null)
        }

        @Composable
        fun Emoji(e: String?, x: Float, y: Float, s: Float) {
            if (e == null) return
            Text(e, fontSize = (s * u).sp, textAlign = TextAlign.Center,
                modifier = Modifier.offset((x * u).dp, (y * u).dp))
        }
        Emoji(AvatarItems.tool(prof), 76f, 62f, 15f)              // права рука
        Emoji(AvatarItems.hobby(open("hobby")), 2f, 62f, 15f)       // ліва рука
        Emoji(AvatarItems.bag(open("bag")), 2f, 82f, 12f)           // біля ніг
        Emoji(AvatarItems.fact(open("fact")), 44f, 78f, 10f)        // медалька
        Emoji(AvatarItems.phobia(open("phobia")), 79f, 2f, 11f)     // бульбашка думок
        if (health != null && health != "Відсутня ліва рука" && health != "Короткозорість" && health != "Сліпота")
            Emoji(AvatarItems.health(health), 2f, 2f, 11f)
        if (bio != null) Text("${bio.age}", fontSize = (9 * u).sp, fontWeight = FontWeight.Bold, color = Color.White,
            modifier = Modifier.offset((80 * u).dp, (86 * u).dp))
        if (!alive) Text("✖", fontSize = (40 * u).sp, color = Bad, modifier = Modifier.offset((30 * u).dp, (20 * u).dp))
    }
}

/** Малюнок у системі координат 100×100. */
private fun DrawScope.drawCharacter(look: Look, bio: Bio?, hat: Hat, health: String?, thinking: Boolean) {
    val k = size.minDimension / 100f
    fun o(x: Float, y: Float) = Offset(x * k, y * k)
    fun sz(w: Float, h: Float) = Size(w * k, h * k)
    fun r(v: Float) = v * k

    val skin = Look.SKINS[look.skin]
    val shirt = Look.SHIRTS[look.shirt]
    val old = bio != null && bio.age >= 60
    val hairColor = if (old) Color(0xFFD5D5D5) else Look.HAIRS[look.hair]
    val hood = shirt.copy(red = shirt.red * 0.7f, green = shirt.green * 0.7f, blue = shirt.blue * 0.7f)

    // фон
    drawCircle(Color(0xFF2B2B2B), r(50f), o(50f, 50f))

    // бульбашка думок (фобія)
    if (thinking) {
        drawCircle(Color.White, r(12f), o(86f, 12f))
        drawCircle(Color.White, r(3f), o(74f, 25f))
        drawCircle(Color.White, r(1.8f), o(70f, 30f))
    }

    // довге волосся позаду голови (жінка)
    if (bio != null && !bio.male) {
        drawRoundRect(hairColor, o(29f, 28f), sz(42f, 36f), CornerRadius(r(14f)))
    }
    // капюшон, поки біологію не відкрито
    if (bio == null) drawCircle(hood, r(23f), o(50f, 39f))

    // тулуб і руки
    val torsoTop = 62f
    drawRoundRect(shirt, o(24f, torsoTop), sz(52f, 44f), CornerRadius(r(14f)))
    drawRoundRect(shirt, o(78f - 4f, torsoTop + 4f), sz(10f, 26f), CornerRadius(r(5f)))   // права (з боку глядача)
    if (health != "Відсутня ліва рука")
        drawRoundRect(shirt, o(16f, torsoTop + 4f), sz(10f, 26f), CornerRadius(r(5f)))
    else drawLine(Ink.copy(alpha = 0.5f), o(22f, torsoTop + 12f), o(26f, torsoTop + 12f), r(1.5f))
    drawCircle(skin, r(4.5f), o(79f, torsoTop + 30f))
    if (health != "Відсутня ліва рука") drawCircle(skin, r(4.5f), o(21f, torsoTop + 30f))

    // вагітність
    if (bio?.pregnant == true) drawOval(shirt.copy(alpha = 1f), o(36f, 76f), sz(28f, 22f))
    if (bio?.pregnant == true) drawOval(Ink.copy(alpha = 0.15f), o(36f, 76f), sz(28f, 22f), style = Stroke(r(1f)))

    // комірець священника
    if (hat == Hat.PRIEST) {
        drawRoundRect(Ink, o(40f, torsoTop - 1f), sz(20f, 7f), CornerRadius(r(3f)))
        drawRect(Color.White, o(47f, torsoTop), sz(6f, 4f))
    }

    // шия і голова
    drawRect(skin, o(45f, 52f), sz(10f, 12f))
    drawCircle(skin, r(17f), o(50f, 40f))

    // обличчя
    drawFace(look.face, old)

    // зачіска
    if (bio != null && hat == Hat.NONE || bio != null && hat == Hat.PRIEST || bio != null && hat == Hat.SPACE) {
        val p = Path().apply {
            moveTo(33f * k, 40f * k)
            cubicTo(33f * k, 18f * k, 67f * k, 18f * k, 67f * k, 40f * k)
            cubicTo(60f * k, 30f * k, 45f * k, 28f * k, 33f * k, 40f * k)
            close()
        }
        drawPath(p, hairColor)
    }
    if (bio == null) {
        // край капюшона над лобом
        drawArc(hood, 180f, 180f, false, o(31f, 20f), sz(38f, 26f), style = Stroke(r(6f)))
    }

    // окуляри зі здоров'я
    if (health == "Короткозорість") {
        drawCircle(Ink, r(5f), o(43f, 39f), style = Stroke(r(1.3f)))
        drawCircle(Ink, r(5f), o(57f, 39f), style = Stroke(r(1.3f)))
        drawLine(Ink, o(48f, 39f), o(52f, 39f), r(1.3f))
    }
    if (health == "Сліпота") drawRoundRect(Ink, o(35f, 35f), sz(30f, 8f), CornerRadius(r(3f)))
    // пластир, якщо є хвороба
    if (health != null && health != "Ідеально здоровий" && health != "Короткозорість" && health != "Сліпота") {
        drawRoundRect(Color(0xFFF5D6A8), o(57f, 45f), sz(8f, 3.5f), CornerRadius(r(1.5f)))
    }

    drawHat(hat, if (bio != null) hairColor else null)
}

private fun DrawScope.drawFace(face: Int, old: Boolean) {
    val k = size.minDimension / 100f
    fun o(x: Float, y: Float) = Offset(x * k, y * k)
    fun sz(w: Float, h: Float) = Size(w * k, h * k)
    val w = 1.6f * k
    when (face) {
        3 -> { drawCircle(Ink, 2.4f * k, o(43f, 38f)); drawCircle(Ink, 2.4f * k, o(57f, 38f)) }
        4 -> { drawCircle(Ink, 2f * k, o(43f, 38f)); drawLine(Ink, o(54f, 38f), o(60f, 38f), w, StrokeCap.Round) }
        2 -> { drawLine(Ink, o(40f, 38f), o(46f, 38f), w, StrokeCap.Round); drawLine(Ink, o(54f, 38f), o(60f, 38f), w, StrokeCap.Round) }
        else -> { drawCircle(Ink, 2f * k, o(43f, 38f)); drawCircle(Ink, 2f * k, o(57f, 38f)) }
    }
    when (face) {
        0 -> drawArc(Ink, 20f, 140f, false, o(42f, 40f), sz(16f, 9f), style = Stroke(w, cap = StrokeCap.Round))
        1 -> drawArc(Color(0xFF7A1E1E), 0f, 180f, true, o(41f, 42f), sz(18f, 10f))
        2 -> drawLine(Ink, o(44f, 48f), o(56f, 48f), w, StrokeCap.Round)
        3 -> drawOval(Ink, o(47f, 45f), sz(6f, 7f))
        4 -> drawArc(Ink, 10f, 100f, false, o(46f, 40f), sz(14f, 9f), style = Stroke(w, cap = StrokeCap.Round))
    }
    // рум'янець
    drawCircle(Color(0x33FF5252), 3f * k, o(38f, 44f)); drawCircle(Color(0x33FF5252), 3f * k, o(62f, 44f))
    if (old) {
        drawLine(Ink.copy(alpha = 0.35f), o(40f, 31f), o(47f, 31f), 0.9f * k)
        drawLine(Ink.copy(alpha = 0.35f), o(53f, 31f), o(60f, 31f), 0.9f * k)
    }
}

private fun DrawScope.drawHat(hat: Hat, hair: Color?) {
    val k = size.minDimension / 100f
    fun o(x: Float, y: Float) = Offset(x * k, y * k)
    fun sz(w: Float, h: Float) = Size(w * k, h * k)
    fun cr(v: Float) = CornerRadius(v * k)
    when (hat) {
        Hat.MEDIC -> {
            drawArc(Color.White, 180f, 180f, true, o(33f, 18f), sz(34f, 22f))
            drawRect(Color(0xFFE53935), o(48f, 21f), sz(4f, 10f)); drawRect(Color(0xFFE53935), o(45f, 24f), sz(10f, 4f))
        }
        Hat.HARDHAT -> {
            drawArc(Color(0xFFFFC107), 180f, 180f, true, o(32f, 15f), sz(36f, 30f))
            drawRoundRect(Color(0xFFFFA000), o(28f, 28f), sz(44f, 4f), cr(2f))
        }
        Hat.CHEF -> {
            drawRect(Color.White, o(37f, 16f), sz(26f, 13f))
            drawCircle(Color.White, 8f * k, o(40f, 14f)); drawCircle(Color.White, 9f * k, o(50f, 10f)); drawCircle(Color.White, 8f * k, o(60f, 14f))
        }
        Hat.HELMET -> {
            drawArc(Color(0xFF556B2F), 180f, 180f, true, o(30f, 16f), sz(40f, 32f))
            drawRoundRect(Color(0xFF3E4F22), o(29f, 30f), sz(42f, 3f), cr(1.5f))
        }
        Hat.POLICE -> {
            drawRoundRect(Color(0xFF1A237E), o(33f, 17f), sz(34f, 10f), cr(3f))
            drawRoundRect(Color(0xFF0D1440), o(33f, 26f), sz(34f, 4f), cr(2f))
            drawCircle(Color(0xFFFFD54F), 2.5f * k, o(50f, 22f))
        }
        Hat.FIRE -> {
            drawArc(Color(0xFFD32F2F), 180f, 180f, true, o(31f, 15f), sz(38f, 30f))
            drawRoundRect(Color(0xFFB71C1C), o(26f, 29f), sz(48f, 4f), cr(2f))
            drawCircle(Color(0xFFFFD54F), 3f * k, o(50f, 22f))
        }
        Hat.CAPTAIN -> {
            drawRoundRect(Color.White, o(32f, 18f), sz(36f, 9f), cr(3f))
            drawRoundRect(Color(0xFF263238), o(34f, 26f), sz(32f, 4f), cr(2f))
            drawCircle(Color(0xFFFFC107), 2.2f * k, o(50f, 22f))
        }
        Hat.SPACE -> {
            drawCircle(Color(0x5581D4FA), 24f * k, o(50f, 40f))
            drawCircle(Color(0xFFB3E5FC), 24f * k, o(50f, 40f), style = Stroke(2f * k))
        }
        Hat.STRAW -> {
            drawOval(Color(0xFFD4A84B), o(25f, 25f), sz(50f, 8f))
            drawArc(Color(0xFFE6C068), 180f, 180f, true, o(36f, 16f), sz(28f, 20f))
            drawRect(Color(0xFF8D6E63), o(36f, 25f), sz(28f, 2.5f))
        }
        Hat.BERET -> {
            drawOval(Color(0xFF8E24AA), o(32f, 18f), sz(38f, 12f))
            drawCircle(Color(0xFF6A1B9A), 1.8f * k, o(52f, 17f))
        }
        Hat.NONE, Hat.PRIEST -> Unit
    }
    // з-під головного убору видно трохи волосся
    if (hair != null && hat != Hat.NONE && hat != Hat.PRIEST && hat != Hat.SPACE) {
        drawRect(hair, o(33f, 30f), sz(3f, 7f)); drawRect(hair, o(64f, 30f), sz(3f, 7f))
    }
}

// ---------------- Вибір зовнішності ----------------

@Composable
fun AvatarPreview(look: Look, size: Dp = 96.dp) = Avatar(look, emptyMap(), emptySet(), size)
