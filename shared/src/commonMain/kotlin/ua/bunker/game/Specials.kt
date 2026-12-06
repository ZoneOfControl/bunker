package ua.bunker.game

import kotlin.random.Random

/** Що треба обрати, щоб зіграти картку. */
enum class Need { NONE, TARGET, TARGET_KEEP, TARGET_PART, CATEGORY, BUNKER }

data class SpecialCard(val id: String, val title: String, val text: String, val need: Need = Need.NONE)

/** Вибір гравця при розіграші. [drawn] — картки, витягнуті з колоди заздалегідь (для «Більше подробиць»). */
data class SpecialArgs(
    val target: String? = null,
    val cat: String? = null,
    val bunker: String? = null,
    val keep: Int = 0,
    val part: String? = null,
    val drawn: List<String> = emptyList(),
)

class SpecialResult(val patch: Map<String, Any?>?, val error: String?)

/** Картки «Особливі умови» та їхні ефекти. */
object Specials {
    val deck = listOf(
        SpecialCard("sex_last", "Секс наостанок", "Якщо ти став вигнанцем, віддай свою картку здоров'я будь-кому, хто проти тебе голосував. Картка одразу відкривається.", Need.TARGET),
        SpecialCard("pills", "Круті пігулки", "Вилучи з гри відкриту картку здоров'я у будь-якого гравця.", Need.TARGET),
        SpecialCard("more_details", "Більше подробиць", "Отримай 2 картки фактів. Одну залиш собі, іншу віддай будь-якому гравцю. Обидві картки відразу відкриваються.", Need.TARGET_KEEP),
        SpecialCard("same_again", "Хочу так само", "Повтори ефект останньої зіграної картки особливих умов."),
        SpecialCard("plan_b", "План Б", "Всі повинні проголосувати знову, обираючи інших кандидатів."),
        SpecialCard("other_prof", "Інша професія", "Отримай та одразу відкрий ще одну картку професій. У фіналі використай будь-яку з них."),
        SpecialCard("need_more", "Мені потрібніше", "Забери собі відкриту картку багажу у будь-якого гравця.", Need.TARGET),
        SpecialCard("revenge", "Помста", "Забери всі відкриті картки багажу у всіх, хто зараз проти тебе голосував."),
        SpecialCard("swap_bio", "Обмін карток", "Обміняйся відкритими картками біології з будь-яким гравцем.", Need.TARGET),
        SpecialCard("swap_fact", "Обмін карток", "Обміняйся відкритими картками фактів з будь-яким гравцем.", Need.TARGET),
        SpecialCard("swap_health", "Обмін карток", "Обміняйся відкритими картками здоров'я з будь-яким гравцем.", Need.TARGET),
        SpecialCard("swap_bag_all", "Обмін карток", "Обміняйся всіма відкритими картками багажу з будь-яким гравцем.", Need.TARGET),
        SpecialCard("honest_fact", "Давайте відверто", "Збери всі відкриті картки фактів у гравців, що не у вигнанні, перетасуй їх та роздай заново."),
        SpecialCard("honest_bag", "Давайте відверто", "Збери всі відкриті картки багажу у гравців, що не у вигнанні, перетасуй їх та роздай заново."),
        SpecialCard("honest_hobby", "Давайте відверто", "Збери всі відкриті картки хобі у гравців, що не у вигнанні, перетасуй їх та роздай заново."),
        SpecialCard("honest_health", "Давайте відверто", "Збери всі відкриті картки здоров'я у гравців, що не у вигнанні, перетасуй їх та роздай заново."),
        SpecialCard("honest_bio", "Давайте відверто", "Збери всі відкриті картки біології у гравців, що не у вигнанні, перетасуй їх та роздай заново."),
        SpecialCard("elixir", "Еліксир молодості", "Твій вік тепер буде дорівнювати віку будь-якого обраного тобою гравця.", Need.TARGET),
        SpecialCard("mistake", "Помилка", "У документах виявлено помилку. Обери собі будь-який вік або гендер із тих, що вже є у відкритих картках серед інших гравців.", Need.TARGET_PART),
        SpecialCard("expired_pills", "Прострочені пігулки", "Вилучи з гри відкриту картку здоров'я у будь-якого гравця. Цей гравець отримує та відразу відкриває випадкову картку фактів.", Need.TARGET),
        SpecialCard("first_found", "Першим знайшов", "Привласни собі будь-яку відкриту картку укриття. Якщо став вигнанцем, забери цю картку із собою.", Need.BUNKER),
        SpecialCard("kompromat", "Компромат", "Голоси проти обраного тобою гравця множаться на два. Але твій голос в цьому раунді не враховується.", Need.TARGET),
        SpecialCard("precise", "Влучний запит", "Обери один тип карток. До кінця раунду в свій хід всі гравці мають відкривати картку цього типу, якщо вона ще не відкрита. Якщо ж відкрита, то можна відкривати будь-яку картку.", Need.CATEGORY),
        SpecialCard("fake_diploma", "Фейковий диплом", "Вилучи з гри відкриту картку професії будь-якого гравця та заміни на випадкову з колоди.", Need.TARGET),
        SpecialCard("friends", "Потоваришуємо?", "Обраний гравець до кінця раунду не голосує проти тебе.", Need.TARGET),
        SpecialCard("black_mark", "Чорна мітка", "Усі, хто зараз голосував проти тебе, отримають +1 голос проти себе у наступному голосуванні."),
        SpecialCard("explored", "Дослідили місцевість", "Вилучи з гри будь-яку відкриту картку укриття та відкрий дві випадкові з колоди.", Need.BUNKER),
        SpecialCard("silence", "Мовчання", "Ніхто не говорить уголос в цьому раунді до голосування. Можна використовувати тільки жести та пантоміму."),
        SpecialCard("discrimination", "Дискримінація", "Голос обраного тобою гравця не враховується в цьому голосуванні.", Need.TARGET),
        SpecialCard("loud", "Гучний голос", "Твій голос рахується як два у цьому голосуванні."),
        SpecialCard("immaculate", "Непорочне зачаття", "Обраний гравець будь-якої статі виявився вагітним. Це вирішує завдання із продовженням роду.", Need.TARGET),
        // ---- нові картки «Укриття №17» ----
        SpecialCard("swap_prof", "Обмін карток", "Обміняйся відкритими картками професій з будь-яким гравцем.", Need.TARGET),
        SpecialCard("therapy", "Сеанс терапії", "Вилучи з гри відкриту картку фобії будь-якого гравця (можна свою).", Need.TARGET),
        SpecialCard("spread_panic", "Паніка заразна", "Позбудься своєї відкритої фобії: передай її будь-якому гравцю. Картка одразу відкривається.", Need.TARGET),
        SpecialCard("hidden_stash", "Схованка", "Отримай та одразу відкрий 2 випадкові картки багажу з колоди."),
        SpecialCard("second_hobby", "Нове захоплення", "Отримай та одразу відкрий ще одну картку хобі."),
        SpecialCard("medical_check", "Медогляд", "Обраний гравець одразу відкриває свою картку здоров'я.", Need.TARGET),
        SpecialCard("interrogation", "Допит", "Обраний гравець одразу відкриває свою картку фактів.", Need.TARGET),
        SpecialCard("confession", "Нічна сповідь", "Усі гравці, що не у вигнанні, одразу відкривають свої картки фактів."),
        SpecialCard("amnesia", "Амнезія", "Вилучи з гри відкриту картку фактів будь-якого гравця.", Need.TARGET),
        SpecialCard("immunity", "Недоторканність", "Голоси проти тебе в цьому голосуванні не враховуються."),
        SpecialCard("slander", "Наклеп", "Обраний гравець отримає +1 голос проти себе в наступному голосуванні.", Need.TARGET),
        SpecialCard("redirect", "Перевести стрілки", "Усі голоси проти тебе в цьому голосуванні переходять на обраного гравця.", Need.TARGET),
        SpecialCard("rejuvenation", "Омолодження", "Ти молодшаєш на 20 років (але не молодше 18)."),
        SpecialCard("old_age", "Прискорене старіння", "Обраний гравець старішає на 30 років (але не більше 99).", Need.TARGET),
        SpecialCard("fertility", "Диво-ліки", "Обраний гравець більше не безплідний.", Need.TARGET),
        SpecialCard("heal", "Чудесне одужання", "Твоя картка здоров'я стає «Ідеально здоровий» і одразу відкривається."),
        SpecialCard("contagion", "Зараза", "Картка здоров'я обраного гравця замінюється копією твоєї відкритої картки здоров'я й одразу відкривається.", Need.TARGET),
        SpecialCard("scouting", "Розвідка", "Відкрий ще одну випадкову картку укриття з колоди."),
        SpecialCard("sabotage", "Диверсія", "Вилучи з гри будь-яку відкриту картку укриття.", Need.BUNKER),
    )

    fun card(id: String?) = deck.firstOrNull { it.id == id }

    /** Картки, що працюють лише з фобіями (не роздаються, якщо фобії вимкнені). */
    val phobiaCards = setOf("therapy", "spread_panic")

    /** Картка, ефект якої реально виконається (для «Хочу так само» — остання зіграна). */
    fun effective(cardId: String?, g: Game?): SpecialCard? =
        if (cardId == "same_again") card(g?.lastSpecial) else card(cardId)

    /** Категорія карток, яку картка вимагає відкритою в цілі. */
    private fun targetCat(id: String) = when (id) {
        "pills", "expired_pills", "swap_health" -> "health"
        "need_more", "swap_bag_all" -> "bag"
        "swap_bio", "elixir", "mistake" -> "bio"
        "swap_fact", "amnesia" -> "fact"
        "fake_diploma", "swap_prof" -> "prof"
        "old_age" -> "bio"
        else -> null
    }

    /** Кого можна обрати ціллю. */
    fun targets(cardId: String, me: Player, room: Room): List<Player> {
        val g = room.game ?: return emptyList()
        val others = room.players.filter { it.id != me.id }
        val cat = targetCat(cardId)
        return when (cardId) {
            "sex_last" -> others.filter { it.id in me.exiledBy }
            "immaculate" -> room.players.filter { it.alive }
            "kompromat", "friends" -> others.filter { it.alive || cardId == "friends" }
            "therapy" -> room.players.filter { it.openKeys("phobia").isNotEmpty() }
            "spread_panic" -> if (me.openKeys("phobia").isEmpty()) emptyList() else others
            "contagion" -> if (me.openKeys("health").isEmpty()) emptyList() else others
            "medical_check" -> others.filter { it.closedKeys("health").isNotEmpty() }
            "interrogation" -> others.filter { it.closedKeys("fact").isNotEmpty() }
            "slander" -> others.filter { it.alive }
            "redirect" -> others.filter { it.alive && it.id in g.candidates }
            "fertility" -> room.players.filter { p -> p.openKeys("bio").any { "безплідн" in p.cards[it]!! } }
            "swap_bio", "swap_fact", "swap_health", "swap_prof" -> if (me.openKeys(cat!!).isEmpty()) emptyList() else others.filter { it.openKeys(cat).isNotEmpty() }
            "swap_bag_all" -> others.filter { it.openKeys("bag").isNotEmpty() || me.openKeys("bag").isNotEmpty() }
            "more_details", "discrimination" -> others
            else -> if (cat != null) others.filter { it.openKeys(cat).isNotEmpty() } else others
        }
    }

    /** Відкриті картки укриття, які можна обрати. */
    fun openBunker(g: Game): List<Pair<String, String>> {
        val main = g.bunkerCards.mapIndexedNotNull { i, c -> if (i < g.round) "c$i" to c else null }
        val extra = g.bunkerExtra.entries.sortedBy { it.key }.map { it.key to it.value }
        return (main + extra).filter { it.first !in g.bunkerRemoved }
    }

    /** Ще не роздані значення з колоди категорії. */
    fun unused(room: Room, cat: String): List<String> {
        val used = room.players.flatMap { p -> p.cards.filterKeys { baseKey(it) == cat }.values }.toSet()
        val all = when (cat) {
            "prof" -> Cards.professions; "fact" -> Cards.facts; "bag" -> Cards.baggage; "hobby" -> Cards.hobbies
            else -> emptyList()
        }
        return all.filter { it !in used }.ifEmpty { all }
    }

    fun drawFacts(room: Room, rnd: Random = Random.Default) = unused(room, "fact").shuffled(rnd).take(2)

    /** Голоси проти [me] «зараз»: поточне голосування або останнє завершене. */
    fun votersAgainst(me: Player, g: Game): List<String> =
        (if (g.phase == "vote") g.votes else g.lastVotes).filterValues { it == me.id }.keys.toList()

    fun setAge(bio: String, age: Int) = bio.replace(Regex("\\d+ (рік|роки|років)"), "$age ${Cards.years(age)}")

    fun setGender(bio: String, male: Boolean): String {
        var b = bio.replaceFirst(Regex("^(Чоловік|Жінка)"), if (male) "Чоловік" else "Жінка")
        b = if (male) b.replace("безплідна", "безплідний").replace("вагітна", "вагітний")
        else b.replace("безплідний", "безплідна").replace("вагітний", "вагітна")
        return b
    }

    /**
     * Розіграти картку персонажа [charId]. Повертає PATCH для Firebase або текст помилки.
     */
    fun play(room: Room, charId: String, args: SpecialArgs, rnd: Random = Random.Default): SpecialResult {
        fun fail(msg: String) = SpecialResult(null, msg)
        if (room.status != "game") return fail("Картку можна зіграти лише під час гри")
        val g = room.game ?: return fail("Гра ще не почалась")
        val me = room.player(charId) ?: return fail("Персонажа не знайдено")
        if (me.specialUsed) return fail("Ти вже зіграв свою картку")
        val own = card(me.special) ?: return fail("У тебе немає картки особливих умов")
        val c = effective(own.id, g) ?: return fail("Ще ніхто не зіграв картку — нема що повторювати")
        val target = args.target?.let { room.player(it) }
        if (c.need in setOf(Need.TARGET, Need.TARGET_KEEP, Need.TARGET_PART)) {
            if (target == null) return fail("Обери гравця")
            if (target.id !in targets(c.id, me, room).map { it.id }) return fail("Цього гравця не можна обрати для цієї картки")
        }

        val ed = Ed(room)
        var what = ""
        fun name(id: String) = room.player(id)?.name ?: "?"

        when (c.id) {
            "sex_last" -> {
                if (me.alive) return fail("Цю картку можна зіграти, лише ставши вигнанцем")
                val k = me.cards.keys.filter { baseKey(it) == "health" }.minOrNull() ?: return fail("У тебе немає картки здоров'я")
                ed.give(me.id, k, target!!.id)
                what = "віддає своє здоров'я гравцю ${target.name}"
            }
            "pills" -> { ed.remove(target!!.id, target.openKeys("health").first()); what = "вилучає здоров'я в ${target.name}" }
            "expired_pills" -> {
                ed.remove(target!!.id, target.openKeys("health").first())
                val f = unused(room, "fact").random(rnd)
                ed.add(target.id, "fact", f)
                what = "вилучає здоров'я в ${target.name}, а той отримує факт «$f»"
            }
            "more_details" -> {
                val drawn = args.drawn.takeIf { it.size == 2 } ?: drawFacts(room, rnd)
                if (drawn.size < 2) return fail("У колоді не лишилось фактів")
                val keep = args.keep.coerceIn(0, 1)
                ed.add(me.id, "fact", drawn[keep])
                ed.add(target!!.id, "fact", drawn[1 - keep])
                what = "бере факт «${drawn[keep]}», а ${target.name} отримує «${drawn[1 - keep]}»"
            }
            "other_prof" -> {
                val pr = unused(room, "prof").random(rnd)
                ed.add(me.id, "prof", pr); what = "отримує ще одну професію: $pr"
            }
            "need_more" -> { ed.give(target!!.id, target.openKeys("bag").first(), me.id); what = "забирає багаж у ${target.name}" }
            "revenge" -> {
                val voters = votersAgainst(me, g)
                if (voters.isEmpty()) return fail("Зараз ніхто не голосував проти тебе")
                var n = 0
                voters.mapNotNull { room.player(it) }.forEach { v -> v.openKeys("bag").forEach { k -> ed.give(v.id, k, me.id); n++ } }
                what = "забирає $n ${plural(n, "картку", "картки", "карток")} багажу в тих, хто голосував проти: ${voters.joinToString { name(it) }}"
            }
            "swap_bio", "swap_fact", "swap_health", "swap_prof" -> {
                val cat = targetCat(c.id)!!
                ed.swap(me.id, me.openKeys(cat).first(), target!!.id, target.openKeys(cat).first())
                what = "обмінюється картками «${categoryLabel(cat)}» з ${target.name}"
            }
            "swap_bag_all" -> {
                val mine = me.openKeys("bag").map { me.cards[it]!! }
                val theirs = target!!.openKeys("bag").map { target.cards[it]!! }
                me.openKeys("bag").forEach { ed.remove(me.id, it) }
                target.openKeys("bag").forEach { ed.remove(target.id, it) }
                theirs.forEach { ed.add(me.id, "bag", it) }
                mine.forEach { ed.add(target.id, "bag", it) }
                what = "обмінюється всім відкритим багажем з ${target.name}"
            }
            "honest_fact", "honest_bag", "honest_hobby", "honest_health", "honest_bio" -> {
                val cat = c.id.removePrefix("honest_")
                val slots = room.alive.flatMap { p -> p.openKeys(cat).map { p.id to it } }
                if (slots.size < 2) return fail("Відкритих карток «${categoryLabel(cat)}» замало, щоб перетасувати")
                val values = slots.map { (pid, k) -> room.player(pid)!!.cards[k]!! }.shuffled(rnd)
                slots.forEachIndexed { i, (pid, k) -> ed.set(pid, k, values[i]) }
                what = "перетасовує відкриті картки «${categoryLabel(cat)}» (${slots.size} шт.)"
            }
            "elixir" -> {
                val age = Bio.parse(target!!.cards[target.openKeys("bio").first()])?.age ?: return fail("Не вдалося прочитати вік")
                me.cards.keys.filter { baseKey(it) == "bio" }.forEach { k -> ed.set(me.id, k, setAge(me.cards[k]!!, age)) }
                what = "тепер має вік як у ${target.name}"
            }
            "mistake" -> {
                val bio = Bio.parse(target!!.cards[target.openKeys("bio").first()]) ?: return fail("Не вдалося прочитати біологію")
                val part = args.part ?: return fail("Обери: вік чи стать")
                me.cards.keys.filter { baseKey(it) == "bio" }.forEach { k ->
                    ed.set(me.id, k, if (part == "age") setAge(me.cards[k]!!, bio.age) else setGender(me.cards[k]!!, bio.male))
                }
                what = if (part == "age") "бере собі вік ${bio.age} (як у ${target.name})" else "бере собі стать як у ${target.name}"
            }
            "fake_diploma" -> {
                val pr = unused(room, "prof").random(rnd)
                ed.set(target!!.id, target.openKeys("prof").first(), pr)
                what = "замінює професію ${target.name} на «$pr»"
            }
            "first_found" -> {
                val key = args.bunker ?: return fail("Обери картку укриття")
                val text = openBunker(g).firstOrNull { it.first == key }?.second ?: return fail("Ця картка укриття закрита або вилучена")
                if (g.bunkerOwner.containsKey(key)) return fail("Цю картку вже хтось привласнив")
                ed.p["game/bunkerOwner/$key"] = me.id
                what = "привласнює картку укриття «$text»"
            }
            "explored" -> {
                val key = args.bunker ?: return fail("Обери картку укриття")
                val text = openBunker(g).firstOrNull { it.first == key }?.second ?: return fail("Ця картка укриття закрита або вилучена")
                val used = g.bunkerCards.toSet() + g.bunkerExtra.values
                val fresh = Cards.bunkerFeatures.filter { it !in used }.shuffled(rnd).take(2)
                ed.p["game/bunkerRemoved/$key"] = true
                var n = g.bunkerExtra.size
                fresh.forEach { ed.p["game/bunkerExtra/x${n++}"] = it }
                what = "вилучає «$text» і відкриває: ${fresh.joinToString()}"
            }
            "precise" -> {
                val cat = args.cat?.takeIf { k -> CATEGORIES.any { it.first == k } } ?: return fail("Обери тип карток")
                ed.p["game/forced"] = mapOf("cat" to cat, "round" to g.round)
                what = "до кінця раунду всі відкривають «${categoryLabel(cat)}», якщо вона ще закрита"
            }
            "silence" -> { ed.p["game/silence"] = g.round; what = "до голосування в цьому раунді всі мовчать — лише жести й пантоміма" }
            "kompromat" -> {
                ed.mod("mul", me.id, target!!.id, g.round, -1)
                ed.mod("ignore", me.id, me.id, g.round, -1)
                what = "у цьому раунді голоси проти ${target.name} множаться на два, а власний голос не враховується"
            }
            "friends" -> { ed.mod("friend", target!!.id, me.id, g.round, -1); what = "${target.name} до кінця раунду не голосує проти нього" }
            "discrimination" -> { ed.mod("ignore", target!!.id, target.id, g.round, g.voteNo); what = "голос ${target.name} не враховується в цьому голосуванні" }
            "loud" -> { ed.mod("loud", me.id, me.id, g.round, g.voteNo); what = "його голос рахується як два в цьому голосуванні" }
            "black_mark" -> {
                val voters = votersAgainst(me, g)
                if (voters.isEmpty()) return fail("Зараз ніхто не голосував проти тебе")
                voters.forEach { ed.p["game/extra/$it"] = (g.extra[it] ?: 0) + 1 }
                what = "${voters.joinToString { name(it) }} отримують +1 голос проти себе в наступному голосуванні"
            }
            "immaculate" -> {
                ed.p["game/miracle"] = target!!.id
                target.cards.keys.filter { baseKey(it) == "bio" }.forEach { k ->
                    val b = target.cards[k]!!
                    if ("вагітн" !in b) ed.set(target.id, k, b + if (b.startsWith("Чоловік")) ", вагітний" else ", вагітна")
                }
                what = "${target.name} виявляється вагітним — завдання з продовженням роду вирішено"
            }
            "therapy" -> { ed.remove(target!!.id, target.openKeys("phobia").first()); what = "вилучає фобію в ${target.name}" }
            "spread_panic" -> {
                val k = me.openKeys("phobia").first()
                val v = me.cards[k]!!
                ed.give(me.id, k, target!!.id)
                what = "передає свою фобію «$v» гравцю ${target.name}"
            }
            "hidden_stash" -> {
                val b = unused(room, "bag").shuffled(rnd).take(2)
                b.forEach { ed.add(me.id, "bag", it) }
                what = "знаходить схованку: ${b.joinToString()}"
            }
            "second_hobby" -> {
                val h = unused(room, "hobby").random(rnd)
                ed.add(me.id, "hobby", h); what = "отримує ще одне хобі: $h"
            }
            "medical_check", "interrogation" -> {
                val cat = if (c.id == "medical_check") "health" else "fact"
                target!!.closedKeys(cat).forEach { ed.reveal(target.id, it) }
                what = "змушує ${target.name} відкрити «${categoryLabel(cat)}»"
            }
            "confession" -> {
                val slots = room.alive.flatMap { p -> p.closedKeys("fact").map { p.id to it } }
                if (slots.isEmpty()) return fail("Усі факти вже відкриті")
                slots.forEach { (pid, k) -> ed.reveal(pid, k) }
                what = "усі відкривають свої факти"
            }
            "amnesia" -> { ed.remove(target!!.id, target.openKeys("fact").first()); what = "вилучає факт у ${target.name}" }
            "immunity" -> { ed.mod("immune", me.id, me.id, g.round, g.voteNo); what = "голоси проти нього в цьому голосуванні не враховуються" }
            "slander" -> {
                ed.p["game/extra/${target!!.id}"] = (g.extra[target.id] ?: 0) + 1
                what = "${target.name} отримує +1 голос проти себе в наступному голосуванні"
            }
            "redirect" -> {
                ed.mod("redirect", me.id, target!!.id, g.round, g.voteNo)
                what = "у цьому голосуванні всі голоси проти нього переходять на ${target.name}"
            }
            "rejuvenation", "old_age" -> {
                val who = if (c.id == "rejuvenation") me else target!!
                var newAge = 0
                who.cards.keys.filter { baseKey(it) == "bio" }.forEach { k ->
                    val age = Bio.parse(who.cards[k])?.age ?: return fail("Не вдалося прочитати вік")
                    newAge = if (c.id == "rejuvenation") maxOf(18, age - 20) else minOf(99, age + 30)
                    ed.set(who.id, k, setAge(who.cards[k]!!, newAge))
                }
                what = if (who == me) "молодшає: тепер йому $newAge ${Cards.years(newAge)}" else "${who.name} старішає: тепер $newAge ${Cards.years(newAge)}"
            }
            "fertility" -> {
                target!!.cards.keys.filter { baseKey(it) == "bio" }.forEach { k ->
                    ed.set(target.id, k, target.cards[k]!!.replace(Regex(",\\s*безплідн(ий|а)"), ""))
                }
                what = "${target.name} більше не безплідний"
            }
            "heal" -> {
                val keys = me.cards.keys.filter { baseKey(it) == "health" }.sorted()
                if (keys.isEmpty()) ed.add(me.id, "health", "Ідеально здоровий")
                else {
                    ed.set(me.id, keys.first(), "Ідеально здоровий"); ed.reveal(me.id, keys.first())
                    keys.drop(1).forEach { ed.remove(me.id, it) }
                }
                what = "одужує: тепер ідеально здоровий"
            }
            "contagion" -> {
                val v = me.cards[me.openKeys("health").first()]!!
                val keys = target!!.cards.keys.filter { baseKey(it) == "health" }.sorted()
                if (keys.isEmpty()) ed.add(target.id, "health", v)
                else { ed.set(target.id, keys.first(), v); ed.reveal(target.id, keys.first()) }
                what = "заражає ${target.name}: «$v»"
            }
            "scouting" -> {
                val used = g.bunkerCards.toSet() + g.bunkerExtra.values
                val fresh = Cards.bunkerFeatures.filter { it !in used }.randomOrNull(rnd) ?: return fail("У колоді не лишилось карток укриття")
                ed.p["game/bunkerExtra/x${g.bunkerExtra.size}"] = fresh
                what = "відкриває картку укриття: $fresh"
            }
            "sabotage" -> {
                val key = args.bunker ?: return fail("Обери картку укриття")
                val text = openBunker(g).firstOrNull { it.first == key }?.second ?: return fail("Ця картка укриття закрита або вилучена")
                ed.p["game/bunkerRemoved/$key"] = true
                what = "вилучає картку укриття «$text»"
            }
            "plan_b" -> {
                when {
                    g.phase == "vote" -> {
                        if (g.votes.isEmpty()) return fail("Ще ніхто не проголосував")
                        ed.p["game/banned"] = g.votes
                        ed.p["game/votes"] = null
                    }
                    g.phase == "result" && g.lastOut != null && g.undoOut == g.lastOut -> {
                        val out = g.lastOut
                        val outP = room.player(out)!!
                        ed.p["players/$out/alive"] = true
                        ed.p["players/$out/exiledBy"] = null
                        outP.revealed.filter { it !in g.undoRevealed }.forEach { ed.p["players/$out/revealed/$it"] = null }
                        ed.p["game/phase"] = "vote"
                        ed.p["game/voteNo"] = maxOf(0, g.voteNo - 1)
                        ed.p["game/candidates"] = g.lastCandidates.ifEmpty { room.players.filter { it.alive || it.id == out }.map { it.id }.toSet() }.associateWith { true }
                        ed.p["game/banned"] = g.lastVotes.ifEmpty { null }
                        ed.p["game/votes"] = null
                        ed.p["game/tally"] = null
                        ed.p["game/lastOut"] = null
                        ed.p["game/undo"] = null
                        ed.p["game/ready"] = null
                    }
                    else -> return fail("«План Б» можна зіграти під час голосування або одразу після вигнання")
                }
                what = "усі голосують знову, обираючи інших кандидатів"
            }
            else -> return fail("Невідома картка")
        }

        ed.p["players/${me.id}/specialUsed"] = true
        ed.p["game/lastSpecial"] = c.id
        val via = if (own.id == "same_again") " (повторює «${c.title}»)" else ""
        ed.p[pad4("game/log/e", g.log.size)] = "🃏 ${me.name} грає «${own.title}»$via: $what"
        return SpecialResult(ed.build(), null)
    }

    private fun plural(n: Int, one: String, few: String, many: String): String {
        val m100 = n % 100; val m10 = n % 10
        return when { m100 in 11..14 -> many; m10 == 1 -> one; m10 in 2..4 -> few; else -> many }
    }

    /** Накопичує зміни карток і будує один PATCH. */
    private class Ed(val room: Room) {
        val p = mutableMapOf<String, Any?>()
        private val cards = room.players.associate { it.id to it.cards.toMutableMap() }
        private val revealed = room.players.associate { it.id to it.revealed.toMutableSet() }
        private var mods = room.game?.mods?.size ?: 0

        fun set(pid: String, key: String, value: String) { cards[pid]!![key] = value }
        fun remove(pid: String, key: String) { cards[pid]!!.remove(key); revealed[pid]!!.remove(key) }
        fun reveal(pid: String, key: String) { revealed[pid]!!.add(key) }

        /** Додати відкриту картку категорії [cat]: на основне місце, якщо воно вільне, інакше як «cat_N». */
        fun add(pid: String, cat: String, value: String) {
            val c = cards[pid]!!
            var key = cat
            var n = 2
            while (key in c) key = "${cat}_${n++}"
            c[key] = value
            revealed[pid]!!.add(key)
        }

        fun give(from: String, key: String, to: String) {
            val v = cards[from]!![key] ?: return
            remove(from, key)
            add(to, baseKey(key), v)
        }

        fun swap(a: String, ka: String, b: String, kb: String) {
            val va = cards[a]!![ka]!!; val vb = cards[b]!![kb]!!
            cards[a]!![ka] = vb; cards[b]!![kb] = va
        }

        fun mod(type: String, who: String, target: String, round: Int, vote: Int) {
            p[pad4("game/mods/m", mods++)] = mapOf("type" to type, "who" to who, "target" to target, "round" to round, "vote" to vote)
        }

        fun build(): Map<String, Any?> {
            for (pl in room.players) {
                val nc = cards[pl.id]!!; val nr = revealed[pl.id]!!
                (pl.cards.keys - nc.keys).forEach { p["players/${pl.id}/cards/$it"] = null }
                nc.forEach { (k, v) -> if (pl.cards[k] != v) p["players/${pl.id}/cards/$k"] = v }
                (pl.revealed - nr).forEach { p["players/${pl.id}/revealed/$it"] = null }
                (nr - pl.revealed).forEach { p["players/${pl.id}/revealed/$it"] = true }
            }
            return p
        }
    }
}
