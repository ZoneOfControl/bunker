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

/** Картки «Особливі умови» з коробки гри та їхні ефекти. */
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
        SpecialCard("first_found", "Першим знайшов", "Привласни собі будь-яку відкриту картку бункера. Якщо став вигнанцем, забери цю картку із собою.", Need.BUNKER),
        SpecialCard("kompromat", "Компромат", "Голоси проти обраного тобою гравця множаться на два. Але твій голос в цьому раунді не враховується.", Need.TARGET),
        SpecialCard("precise", "Влучний запит", "Обери один тип карток. До кінця раунду в свій хід всі гравці мають відкривати картку цього типу, якщо вона ще не відкрита. Якщо ж відкрита, то можна відкривати будь-яку картку.", Need.CATEGORY),
        SpecialCard("fake_diploma", "Фейковий диплом", "Вилучи з гри відкриту картку професії будь-якого гравця та заміни на випадкову з колоди.", Need.TARGET),
        SpecialCard("friends", "Потоваришуємо?", "Обраний гравець до кінця раунду не голосує проти тебе.", Need.TARGET),
        SpecialCard("black_mark", "Чорна мітка", "Усі, хто зараз голосував проти тебе, отримають +1 голос проти себе у наступному голосуванні."),
        SpecialCard("explored", "Дослідили місцевість", "Вилучи з гри будь-яку відкриту картку бункера та відкрий дві випадкові з колоди.", Need.BUNKER),
        SpecialCard("silence", "Мовчання", "Ніхто не говорить уголос в цьому раунді до голосування. Можна використовувати тільки жести та пантоміму."),
        SpecialCard("discrimination", "Дискримінація", "Голос обраного тобою гравця не враховується в цьому голосуванні.", Need.TARGET),
        SpecialCard("loud", "Гучний голос", "Твій голос рахується як два у цьому голосуванні."),
        SpecialCard("immaculate", "Непорочне зачаття", "Обраний гравець будь-якої статі виявився вагітним. Це вирішує завдання із продовженням роду.", Need.TARGET),
    )

    fun card(id: String?) = deck.firstOrNull { it.id == id }

    /** Картка, ефект якої реально виконається (для «Хочу так само» — остання зіграна). */
    fun effective(cardId: String?, g: Game?): SpecialCard? =
        if (cardId == "same_again") card(g?.lastSpecial) else card(cardId)

    /** Категорія карток, яку картка вимагає відкритою в цілі. */
    private fun targetCat(id: String) = when (id) {
        "pills", "expired_pills", "swap_health" -> "health"
        "need_more", "swap_bag_all" -> "bag"
        "swap_bio", "elixir", "mistake" -> "bio"
        "swap_fact" -> "fact"
        "fake_diploma" -> "prof"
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
            "swap_bio", "swap_fact", "swap_health" -> if (me.openKeys(cat!!).isEmpty()) emptyList() else others.filter { it.openKeys(cat).isNotEmpty() }
            "swap_bag_all" -> others.filter { it.openKeys("bag").isNotEmpty() || me.openKeys("bag").isNotEmpty() }
            "more_details", "discrimination" -> others
            else -> if (cat != null) others.filter { it.openKeys(cat).isNotEmpty() } else others
        }
    }

    /** Відкриті картки бункера, які можна обрати. */
    fun openBunker(g: Game): List<Pair<String, String>> {
        val main = g.bunkerCards.mapIndexedNotNull { i, c -> if (i < g.round) "c$i" to c else null }
        val extra = g.bunkerExtra.entries.sortedBy { it.key }.map { it.key to it.value }
        return (main + extra).filter { it.first !in g.bunkerRemoved }
    }

    /** Ще не роздані значення з колоди категорії. */
    fun unused(room: Room, cat: String): List<String> {
        val used = room.players.flatMap { p -> p.cards.filterKeys { baseKey(it) == cat }.values }.toSet()
        val all = when (cat) { "prof" -> Cards.professions; "fact" -> Cards.facts; else -> emptyList() }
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
            "swap_bio", "swap_fact", "swap_health" -> {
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
                val key = args.bunker ?: return fail("Обери картку бункера")
                val text = openBunker(g).firstOrNull { it.first == key }?.second ?: return fail("Ця картка бункера закрита або вилучена")
                if (g.bunkerOwner.containsKey(key)) return fail("Цю картку вже хтось привласнив")
                ed.p["game/bunkerOwner/$key"] = me.id
                what = "привласнює картку бункера «$text»"
            }
            "explored" -> {
                val key = args.bunker ?: return fail("Обери картку бункера")
                val text = openBunker(g).firstOrNull { it.first == key }?.second ?: return fail("Ця картка бункера закрита або вилучена")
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
        ed.p["game/log/e%04d".format(g.log.size)] = "🃏 ${me.name} грає «${own.title}»$via: $what"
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
            p["game/mods/m%04d".format(mods++)] = mapOf("type" to type, "who" to who, "target" to target, "round" to round, "vote" to vote)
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
