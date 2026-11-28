package ua.bunker.game

/** Дані персонажа (без малювання): спільні для Android, Mac і веб-версії. */

// ---------------- Зовнішність, яку гравець обирає сам ----------------

/** Вибір гравця в лобі. Зберігається в Firebase як рядок "skin,hair,shirt,face". */
data class Look(val skin: Int = 1, val hair: Int = 0, val shirt: Int = 0, val face: Int = 0) {
    fun encode() = "$skin,$hair,$shirt,$face"

    companion object {
        /** Кольори у форматі 0xAARRGGBB. */
        val SKIN_ARGB = listOf(0xFFFFE0C4, 0xFFF1C27D, 0xFFE0AC69, 0xFFC68642, 0xFF8D5524, 0xFF5C3A1E)
        val HAIR_ARGB = listOf(0xFF2B1B10, 0xFF6B4226, 0xFFB5651D, 0xFFE8C872, 0xFFC0392B, 0xFF1E1E1E, 0xFF7E57C2, 0xFF26A69A)
        val SHIRT_ARGB = listOf(0xFFFF9800, 0xFF42A5F5, 0xFF66BB6A, 0xFFEF5350, 0xFFAB47BC, 0xFF26C6DA, 0xFFFFCA28, 0xFF78909C)
        val FACES = listOf("Усмішка", "Регіт", "Серйозний", "Здивований", "Хитрун")

        fun decode(s: String?): Look {
            val n = s?.split(",")?.map { it.trim().toIntOrNull() ?: 0 } ?: return Look()
            fun at(i: Int, max: Int) = (n.getOrNull(i) ?: 0).coerceIn(0, max - 1)
            return Look(at(0, SKIN_ARGB.size), at(1, HAIR_ARGB.size), at(2, SHIRT_ARGB.size), at(3, FACES.size))
        }

        fun random(rnd: kotlin.random.Random = kotlin.random.Random.Default) =
            Look(rnd.nextInt(SKIN_ARGB.size), rnd.nextInt(HAIR_ARGB.size), rnd.nextInt(SHIRT_ARGB.size), rnd.nextInt(FACES.size))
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
            return Bio(male = s.startsWith("Чоловік"), age = age, pregnant = "вагітн" in s)
        }
    }
}

