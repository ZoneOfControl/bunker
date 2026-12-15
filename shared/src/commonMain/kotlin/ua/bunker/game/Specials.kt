package ua.bunker.game

import kotlin.random.Random

/** Що треба обрати, щоб зіграти картку. */
enum class Need { NONE, TARGET, TARGET_KEEP, TARGET_PART, CATEGORY, BUNKER }

/** Картка «Особливі умови». [ukTitle]/[ukText] — українською; [title]/[text] — поточною мовою. */
data class SpecialCard(val id: String, val ukTitle: String, val ukText: String, val need: Need = Need.NONE) {
    val title: String get() = DeckText.current.specials[id]?.first ?: ukTitle
    val text: String get() = DeckText.current.specials[id]?.second ?: ukText
}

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
            "fertility" -> room.players.filter { p -> p.openKeys("bio").any { Bio.parse(p.cards[it])?.sterile == true } }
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

    /** Ще не роздані картки категорії (коди). */
    fun unused(room: Room, cat: String): List<String> {
        val used = room.players.flatMap { p -> p.cards.filterKeys { baseKey(it) == cat }.values }.toSet()
        val size = when (cat) {
            "prof" -> Cards.professions.size; "fact" -> Cards.facts.size; "bag" -> Cards.baggage.size; "hobby" -> Cards.hobbies.size
            else -> 0
        }
        val all = (0 until size).map { Code.card(cat, it) } + Packs.codes(room.packs, cat)
        return all.filter { it !in used }.ifEmpty { all }
    }

    /** Картки укриття, яких ще немає в грі (коди). */
    fun unusedBunker(g: Game): List<String> {
        val used = g.bunkerCards.toSet() + g.bunkerExtra.values
        return Cards.bunkerFeatures.indices.map { Code.card("bf", it) }.filter { it !in used }
    }

    fun drawFacts(room: Room, rnd: Random = Random.Default) = unused(room, "fact").shuffled(rnd).take(2)

    /** Голоси проти [me] «зараз»: поточне голосування або останнє завершене. */
    fun votersAgainst(me: Player, g: Game): List<String> =
        (if (g.phase == "vote") g.votes else g.lastVotes).filterValues { it == me.id }.keys.toList()

    /** Змінити біологію (код або старий текст) і повернути як код. */
    fun editBio(bio: String, f: (Bio) -> Bio): String = Bio.parse(bio)?.let { Code.bio(f(it)) } ?: bio

    fun setAge(bio: String, age: Int) = editBio(bio) { it.copy(age = age) }
    fun setGender(bio: String, male: Boolean) = editBio(bio) { it.copy(male = male) }

    /**
     * Розіграти картку персонажа [charId]. Повертає PATCH для Firebase або текст помилки (мовою гравця).
     */
    fun play(room: Room, charId: String, args: SpecialArgs, rnd: Random = Random.Default): SpecialResult {
        fun fail(msg: String) = SpecialResult(null, msg)
        val chooseBunker = { tr("Choose a shelter card", "Обери картку укриття", "Выбери карту убежища", "Wähle eine Bunkerkarte", "Elige una carta de refugio", "Scegli una carta rifugio", "Escolha uma carta de abrigo") }
        val bunkerClosed = { tr("That shelter card is hidden or removed", "Ця картка укриття закрита або вилучена", "Эта карта убежища закрыта или убрана", "Diese Bunkerkarte ist verdeckt oder entfernt", "Esa carta de refugio está oculta o eliminada", "Questa carta rifugio è coperta o eliminata", "Essa carta de abrigo está oculta ou foi tirada") }
        val noVoters = { tr("Nobody voted against you right now", "Зараз ніхто не голосував проти тебе", "Сейчас никто не голосовал против тебя", "Gerade hat niemand gegen dich gestimmt", "Ahora mismo nadie ha votado contra ti", "In questo momento nessuno ha votato contro di te", "Agora ninguém votou contra você") }
        val badAge = { tr("Couldn't read the age", "Не вдалося прочитати вік", "Не удалось прочитать возраст", "Alter konnte nicht gelesen werden", "No se pudo leer la edad", "Impossibile leggere l'età", "Não foi possível ler a idade") }
        if (room.status != "game") return fail(tr("You can only play a card during the game", "Картку можна зіграти лише під час гри", "Карту можно сыграть только во время игры", "Karten kann man nur während des Spiels spielen", "Solo puedes jugar una carta durante la partida", "Puoi giocare una carta solo durante la partita", "Só dá para jogar uma carta durante o jogo"))
        val g = room.game ?: return fail(tr("The game hasn't started yet", "Гра ще не почалась", "Игра ещё не началась", "Das Spiel hat noch nicht begonnen", "La partida aún no ha empezado", "La partita non è ancora iniziata", "O jogo ainda não começou"))
        val me = room.player(charId) ?: return fail(tr("Character not found", "Персонажа не знайдено", "Персонаж не найден", "Figur nicht gefunden", "Personaje no encontrado", "Personaggio non trovato", "Personagem não encontrado"))
        if (me.specialUsed) return fail(tr("You've already played your card", "Ти вже зіграв свою картку", "Ты уже сыграл свою карту", "Du hast deine Karte schon gespielt", "Ya has jugado tu carta", "Hai già giocato la tua carta", "Você já jogou sua carta"))
        val own = card(me.special) ?: return fail(tr("You don't have a special conditions card", "У тебе немає картки особливих умов", "У тебя нет карты особых условий", "Du hast keine Sonderbedingungskarte", "No tienes carta de condiciones especiales", "Non hai una carta condizioni speciali", "Você não tem carta de condições especiais"))
        val c = effective(own.id, g) ?: return fail(tr("Nobody has played a card yet — nothing to repeat", "Ще ніхто не зіграв картку — нема що повторювати", "Ещё никто не сыграл карту — нечего повторять", "Noch hat niemand eine Karte gespielt — nichts zu wiederholen", "Nadie ha jugado aún una carta: no hay nada que repetir", "Nessuno ha ancora giocato una carta: niente da ripetere", "Ninguém jogou uma carta ainda — não há o que repetir"))
        val target = args.target?.let { room.player(it) }
        if (c.need in setOf(Need.TARGET, Need.TARGET_KEEP, Need.TARGET_PART)) {
            if (target == null) return fail(tr("Choose a player", "Обери гравця", "Выбери игрока", "Wähle einen Spieler", "Elige a un jugador", "Scegli un giocatore", "Escolha um jogador"))
            if (target.id !in targets(c.id, me, room).map { it.id }) return fail(tr("You can't choose this player for this card", "Цього гравця не можна обрати для цієї картки", "Этого игрока нельзя выбрать для этой карты", "Diesen Spieler kannst du für diese Karte nicht wählen", "No puedes elegir a este jugador para esta carta", "Non puoi scegliere questo giocatore per questa carta", "Não dá para escolher esse jogador para esta carta"))
        }

        val ed = Ed(room)
        // аргументи для запису в журналі (див. LogText.special)
        var what: List<Any?> = emptyList()

        when (c.id) {
            "sex_last" -> {
                if (me.alive) return fail(tr("You can only play this card after being exiled", "Цю картку можна зіграти, лише ставши вигнанцем", "Эту карту можно сыграть, только став изгнанником", "Diese Karte kannst du erst nach deiner Verbannung spielen", "Solo puedes jugar esta carta tras ser desterrado", "Puoi giocare questa carta solo dopo essere stato esiliato", "Só dá para jogar esta carta depois de ser exilado"))
                val k = me.cards.keys.filter { baseKey(it) == "health" }.minOrNull() ?: return fail(tr("You don't have a health card", "У тебе немає картки здоров'я", "У тебя нет карты здоровья", "Du hast keine Gesundheitskarte", "No tienes carta de salud", "Non hai una carta salute", "Você não tem carta de saúde"))
                ed.give(me.id, k, target!!.id)
                what = listOf(target.id)
            }
            "pills" -> { ed.remove(target!!.id, target.openKeys("health").first()); what = listOf(target.id) }
            "expired_pills" -> {
                ed.remove(target!!.id, target.openKeys("health").first())
                val f = unused(room, "fact").random(rnd)
                ed.add(target.id, "fact", f)
                what = listOf(target.id, f)
            }
            "more_details" -> {
                val drawn = args.drawn.takeIf { it.size == 2 } ?: drawFacts(room, rnd)
                if (drawn.size < 2) return fail(tr("There are no facts left in the deck", "У колоді не лишилось фактів", "В колоде не осталось фактов", "Im Stapel sind keine Fakten mehr", "No quedan hechos en el mazo", "Nel mazzo non ci sono più fatti", "Não sobrou nenhum fato no baralho"))
                val keep = args.keep.coerceIn(0, 1)
                ed.add(me.id, "fact", drawn[keep])
                ed.add(target!!.id, "fact", drawn[1 - keep])
                what = listOf(drawn[keep], target.id, drawn[1 - keep])
            }
            "other_prof" -> {
                val pr = unused(room, "prof").random(rnd)
                ed.add(me.id, "prof", pr); what = listOf(pr)
            }
            "need_more" -> { ed.give(target!!.id, target.openKeys("bag").first(), me.id); what = listOf(target.id) }
            "revenge" -> {
                val voters = votersAgainst(me, g)
                if (voters.isEmpty()) return fail(noVoters())
                var n = 0
                voters.mapNotNull { room.player(it) }.forEach { v -> v.openKeys("bag").forEach { k -> ed.give(v.id, k, me.id); n++ } }
                what = listOf(n, voters.joinToString(","))
            }
            "swap_bio", "swap_fact", "swap_health", "swap_prof" -> {
                val cat = targetCat(c.id)!!
                ed.swap(me.id, me.openKeys(cat).first(), target!!.id, target.openKeys(cat).first())
                what = listOf(target.id)
            }
            "swap_bag_all" -> {
                val mine = me.openKeys("bag").map { me.cards[it]!! }
                val theirs = target!!.openKeys("bag").map { target.cards[it]!! }
                me.openKeys("bag").forEach { ed.remove(me.id, it) }
                target.openKeys("bag").forEach { ed.remove(target.id, it) }
                theirs.forEach { ed.add(me.id, "bag", it) }
                mine.forEach { ed.add(target.id, "bag", it) }
                what = listOf(target.id)
            }
            "honest_fact", "honest_bag", "honest_hobby", "honest_health", "honest_bio" -> {
                val cat = c.id.removePrefix("honest_")
                val slots = room.alive.flatMap { p -> p.openKeys(cat).map { p.id to it } }
                if (slots.size < 2) {
                    val l = categoryLabel(cat)
                    return fail(tr("Too few revealed «$l» cards to reshuffle", "Відкритих карток «$l» замало, щоб перетасувати", "Открытых карт «$l» слишком мало, чтобы перетасовать", "Zu wenige offene „$l“-Karten zum Mischen", "Hay muy pocas cartas de «$l» reveladas para barajar", "Troppe poche carte «$l» scoperte per rimescolare", "Poucas cartas de «$l» reveladas para embaralhar"))
                }
                val values = slots.map { (pid, k) -> room.player(pid)!!.cards[k]!! }.shuffled(rnd)
                slots.forEachIndexed { i, (pid, k) -> ed.set(pid, k, values[i]) }
                what = listOf(slots.size)
            }
            "elixir" -> {
                val age = Bio.parse(target!!.cards[target.openKeys("bio").first()])?.age ?: return fail(badAge())
                me.cards.keys.filter { baseKey(it) == "bio" }.forEach { k -> ed.set(me.id, k, setAge(me.cards[k]!!, age)) }
                what = listOf(target.id)
            }
            "mistake" -> {
                val bio = Bio.parse(target!!.cards[target.openKeys("bio").first()]) ?: return fail(tr("Couldn't read the biology", "Не вдалося прочитати біологію", "Не удалось прочитать биологию", "Biologie konnte nicht gelesen werden", "No se pudo leer la biología", "Impossibile leggere la biologia", "Não foi possível ler a biologia"))
                val part = args.part ?: return fail(tr("Choose: age or sex", "Обери: вік чи стать", "Выбери: возраст или пол", "Wähle: Alter oder Geschlecht", "Elige: edad o sexo", "Scegli: età o sesso", "Escolha: idade ou sexo"))
                me.cards.keys.filter { baseKey(it) == "bio" }.forEach { k ->
                    ed.set(me.id, k, if (part == "age") setAge(me.cards[k]!!, bio.age) else setGender(me.cards[k]!!, bio.male))
                }
                what = listOf(if (part == "age") "age" else "sex", bio.age, target.id)
            }
            "fake_diploma" -> {
                val pr = unused(room, "prof").random(rnd)
                ed.set(target!!.id, target.openKeys("prof").first(), pr)
                what = listOf(target.id, pr)
            }
            "first_found" -> {
                val key = args.bunker ?: return fail(chooseBunker())
                val text = openBunker(g).firstOrNull { it.first == key }?.second ?: return fail(bunkerClosed())
                if (g.bunkerOwner.containsKey(key)) return fail(tr("Someone has already claimed this card", "Цю картку вже хтось привласнив", "Эту карту уже кто-то присвоил", "Diese Karte hat sich schon jemand angeeignet", "Alguien ya se ha quedado esta carta", "Qualcuno si è già appropriato di questa carta", "Alguém já ficou com essa carta"))
                ed.p["game/bunkerOwner/$key"] = me.id
                what = listOf(text)
            }
            "explored" -> {
                val key = args.bunker ?: return fail(chooseBunker())
                val text = openBunker(g).firstOrNull { it.first == key }?.second ?: return fail(bunkerClosed())
                val fresh = unusedBunker(g).shuffled(rnd).take(2)
                ed.p["game/bunkerRemoved/$key"] = true
                var n = g.bunkerExtra.size
                fresh.forEach { ed.p["game/bunkerExtra/x${n++}"] = it }
                what = listOf(text, fresh.joinToString(","))
            }
            "precise" -> {
                val cat = args.cat?.takeIf { k -> k in CATEGORY_KEYS } ?: return fail(tr("Choose a card type", "Обери тип карток", "Выбери тип карт", "Wähle einen Kartentyp", "Elige un tipo de carta", "Scegli un tipo di carta", "Escolha um tipo de carta"))
                ed.p["game/forced"] = mapOf("cat" to cat, "round" to g.round)
                what = listOf(cat)
            }
            "silence" -> { ed.p["game/silence"] = g.round }
            "kompromat" -> {
                ed.mod("mul", me.id, target!!.id, g.round, -1)
                ed.mod("ignore", me.id, me.id, g.round, -1)
                what = listOf(target.id)
            }
            "friends" -> { ed.mod("friend", target!!.id, me.id, g.round, -1); what = listOf(target.id) }
            "discrimination" -> { ed.mod("ignore", target!!.id, target.id, g.round, g.voteNo); what = listOf(target.id) }
            "loud" -> { ed.mod("loud", me.id, me.id, g.round, g.voteNo) }
            "black_mark" -> {
                val voters = votersAgainst(me, g)
                if (voters.isEmpty()) return fail(noVoters())
                voters.forEach { ed.p["game/extra/$it"] = (g.extra[it] ?: 0) + 1 }
                what = listOf(voters.joinToString(","))
            }
            "immaculate" -> {
                ed.p["game/miracle"] = target!!.id
                target.cards.keys.filter { baseKey(it) == "bio" }.forEach { k ->
                    ed.set(target.id, k, editBio(target.cards[k]!!) { it.copy(pregnant = true) })
                }
                what = listOf(target.id)
            }
            "therapy" -> { ed.remove(target!!.id, target.openKeys("phobia").first()); what = listOf(target.id) }
            "spread_panic" -> {
                val k = me.openKeys("phobia").first()
                val v = me.cards[k]!!
                ed.give(me.id, k, target!!.id)
                what = listOf(v, target.id)
            }
            "hidden_stash" -> {
                val b = unused(room, "bag").shuffled(rnd).take(2)
                b.forEach { ed.add(me.id, "bag", it) }
                what = listOf(b.joinToString(","))
            }
            "second_hobby" -> {
                val h = unused(room, "hobby").random(rnd)
                ed.add(me.id, "hobby", h); what = listOf(h)
            }
            "medical_check", "interrogation" -> {
                val cat = if (c.id == "medical_check") "health" else "fact"
                target!!.closedKeys(cat).forEach { ed.reveal(target.id, it) }
                what = listOf(target.id)
            }
            "confession" -> {
                val slots = room.alive.flatMap { p -> p.closedKeys("fact").map { p.id to it } }
                if (slots.isEmpty()) return fail(tr("All facts are already revealed", "Усі факти вже відкриті", "Все факты уже открыты", "Alle Fakten sind schon aufgedeckt", "Todos los hechos ya están revelados", "Tutti i fatti sono già scoperti", "Todos os fatos já foram revelados"))
                slots.forEach { (pid, k) -> ed.reveal(pid, k) }
            }
            "amnesia" -> { ed.remove(target!!.id, target.openKeys("fact").first()); what = listOf(target.id) }
            "immunity" -> { ed.mod("immune", me.id, me.id, g.round, g.voteNo) }
            "slander" -> {
                ed.p["game/extra/${target!!.id}"] = (g.extra[target.id] ?: 0) + 1
                what = listOf(target.id)
            }
            "redirect" -> {
                ed.mod("redirect", me.id, target!!.id, g.round, g.voteNo)
                what = listOf(target.id)
            }
            "rejuvenation", "old_age" -> {
                val who = if (c.id == "rejuvenation") me else target!!
                var newAge = 0
                who.cards.keys.filter { baseKey(it) == "bio" }.forEach { k ->
                    val age = Bio.parse(who.cards[k])?.age ?: return fail(badAge())
                    newAge = if (c.id == "rejuvenation") maxOf(18, age - 20) else minOf(99, age + 30)
                    ed.set(who.id, k, setAge(who.cards[k]!!, newAge))
                }
                what = if (c.id == "rejuvenation") listOf(newAge) else listOf(who.id, newAge)
            }
            "fertility" -> {
                target!!.cards.keys.filter { baseKey(it) == "bio" }.forEach { k ->
                    ed.set(target.id, k, editBio(target.cards[k]!!) { it.copy(sterile = false) })
                }
                what = listOf(target.id)
            }
            "heal" -> {
                val healthy = Code.health(0, null)
                val keys = me.cards.keys.filter { baseKey(it) == "health" }.sorted()
                if (keys.isEmpty()) ed.add(me.id, "health", healthy)
                else {
                    ed.set(me.id, keys.first(), healthy); ed.reveal(me.id, keys.first())
                    keys.drop(1).forEach { ed.remove(me.id, it) }
                }
            }
            "contagion" -> {
                val v = me.cards[me.openKeys("health").first()]!!
                val keys = target!!.cards.keys.filter { baseKey(it) == "health" }.sorted()
                if (keys.isEmpty()) ed.add(target.id, "health", v)
                else { ed.set(target.id, keys.first(), v); ed.reveal(target.id, keys.first()) }
                what = listOf(target.id, v)
            }
            "scouting" -> {
                val fresh = unusedBunker(g).randomOrNull(rnd) ?: return fail(tr("There are no shelter cards left in the deck", "У колоді не лишилось карток укриття", "В колоде не осталось карт убежища", "Im Stapel sind keine Bunkerkarten mehr", "No quedan cartas de refugio en el mazo", "Nel mazzo non ci sono più carte rifugio", "Não sobrou nenhuma carta de abrigo no baralho"))
                ed.p["game/bunkerExtra/x${g.bunkerExtra.size}"] = fresh
                what = listOf(fresh)
            }
            "sabotage" -> {
                val key = args.bunker ?: return fail(chooseBunker())
                val text = openBunker(g).firstOrNull { it.first == key }?.second ?: return fail(bunkerClosed())
                ed.p["game/bunkerRemoved/$key"] = true
                what = listOf(text)
            }
            "plan_b" -> {
                when {
                    g.phase == "vote" -> {
                        if (g.votes.isEmpty()) return fail(tr("Nobody has voted yet", "Ще ніхто не проголосував", "Ещё никто не проголосовал", "Noch hat niemand abgestimmt", "Nadie ha votado todavía", "Nessuno ha ancora votato", "Ninguém votou ainda"))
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
                    else -> return fail(tr("«Plan B» can be played during a vote or right after an exile", "«План Б» можна зіграти під час голосування або одразу після вигнання", "«План Б» можно сыграть во время голосования или сразу после изгнания", "„Plan B“ kann man während einer Abstimmung oder direkt nach einer Verbannung spielen", "«Plan B» se puede jugar durante una votación o justo después de un destierro", "«Piano B» si può giocare durante una votazione o subito dopo un esilio", "«Plano B» pode ser jogado durante uma votação ou logo após um exílio"))
                }
            }
            else -> return fail(tr("Unknown card", "Невідома картка", "Неизвестная карта", "Unbekannte Karte", "Carta desconocida", "Carta sconosciuta", "Carta desconhecida"))
        }

        ed.p["players/${me.id}/specialUsed"] = true
        ed.p["game/lastSpecial"] = c.id
        ed.p[pad4("game/log/e", g.log.size)] = LogText.entry("sp", me.id, own.id, c.id, *what.toTypedArray())
        return SpecialResult(ed.build(), null)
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
