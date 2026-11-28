package ua.bunker.game

/** Звукові сигнали подій гри. */
enum class Sound { TURN, VOTE, CARD, EXILE, TIMER }

/** Тексти гри, спільні для всіх версій (Android, Mac, веб). */
object Texts {
    /** Заголовок фази, підказка й на кого чекаємо. */
    fun phase(room: Room, g: Game): Triple<String, String, List<Player>> {
        val alive = room.alive
        val left = Logic.votesLeft(room, g)
        return when (g.phase) {
            "reveal" -> Triple(
                "Відкриття карток",
                (if (g.round == 1) "У 1-му раунді всі відкривають професію. Розкажи, чому ти потрібен в укритті (≈30 с)."
                else "Відкрий одну картку на вибір і поясни, чому ти потрібен в укритті (≈30 с).") +
                    if (alive.size < room.players.size) " Вигнанці карток не відкривають." else "",
                alive.filter { Logic.mustReveal(it, g) },
            )
            "discuss" -> Triple(
                "Обговорення",
                when {
                    left > 0 -> "Загальне обговорення (≈1 хв): пропонуйте кандидатів на вигнання. Потім голосування" +
                        (if (left > 1) " — у цьому раунді їх $left." else ".")
                    g.round >= Logic.ROUNDS -> "Це останній раунд. Після обговорення — фінал."
                    else -> "У цьому раунді голосування немає. Коли всі готові — наступний раунд."
                },
                Logic.waitingReady(room, g),
            )
            "vote" -> Triple(
                if (g.revote) "Переголосування" else "Голосування",
                (if (g.revote) "Нічия! Голосуйте ще раз лише між: ${g.candidates.mapNotNull { room.player(it)?.name }.joinToString()}. Якщо знову нічия — вирішить жереб."
                else "Обери, кого вигнати (кнопка біля гравця).") + " Голосують усі, вигнанці теж.",
                Logic.waitingVoters(room, g),
            )
            "result" -> Triple(
                "Результат",
                (g.lastOut?.let { "${room.player(it)?.name} стає вигнанцем і відкриває всі картки." } ?: "Цього разу ніхто не вигнаний.") +
                    if (left > 0) " Далі — ще одне голосування." else "",
                Logic.waitingReady(room, g),
            )
            else -> Triple("", "", emptyList())
        }
    }

    /** Результат цілі гри у фіналі: (перемога?, текст). */
    fun goal(g: Game, survivors: List<Player>): Pair<Boolean, String> {
        val revival = g.goal == "revival"
        val miracle = survivors.firstOrNull { it.id == g.miracle }
        return Logic.goalReached(g, survivors) to when {
            !revival -> "Усі, хто потрапив в укриття, перемогли!"
            miracle != null -> "${miracle.name} вагітний завдяки картці «${Specials.title("immaculate")}» — рід продовжиться. Перемога!"
            Logic.hasCouple(survivors) -> "В укритті є чоловік і жінка — рід можна продовжити. Перемога!" +
                "\nЯкщо вік, безплідність чи інше викликає сумнів — вирішіть обговоренням, голосуванням або монеткою."
            else -> "В укритті немає пари різної статі — рід не продовжиться. Поразка."
        }
    }

    const val RULES = "Світ спіткала катастрофа. Укриття вміщує лише половину персонажів. Гра йде 5 раундів.\n\n" +
        "• Кожен персонаж має таємні картки: професія, вік і стать, здоров'я, хобі, багаж, факт, а також фобія, якщо її увімкнено.\n" +
        "• Козир (якщо увімкнено) — таємна картка з несподіваною дією. Зіграти її можна будь-коли, навіть після вигнання.\n" +
        "• Щораунду відкривається ще одна картка укриття — усього їх 5.\n" +
        "• У свій хід персонаж відкриває одну картку (у першому раунді — професію) і доводить, що без нього в укритті не обійтися.\n" +
        "• Починаючи з 2-го раунду, у раунді від 0 до 2 голосувань — скільки саме, залежить від кількості персонажів, застосунок рахує сам. " +
        "Якщо голоси розділилися порівну, лідери мають хвилину на виправдання, далі переголосування; знову порівну — вирішує жереб.\n" +
        "• Вигнаний персонаж одразу показує всі свої картки, але голосувати не перестає.\n" +
        "• Хто протримався 5 раундів, той заходить в укриття. Ціль «Вижити» (до 7 персонажів): просто опинитися всередині. " +
        "Ціль «Продовжити рід» (8 і більше): серед тих, хто всередині, має бути пара, здатна мати дітей.\n" +
        "• Якщо вас двоє чи троє, кожен веде двох персонажів.\n\n" +
        "Говоріть голосом у Discord чи Telegram, а все інше застосунок зробить сам."
}

/** Опис укриття: базові умови + відкриті картки укриття (по одній за раунд). */
fun bunkerText(g: Game, all: Boolean = false, owners: Map<String, String> = emptyMap()): String = buildString {
    g.bunker.forEach { append("• ").append(it).append('\n') }
    if (g.bunkerCards.isNotEmpty()) {
        val open = if (all) g.bunkerCards.size else g.round.coerceAtMost(g.bunkerCards.size)
        append("\nКартки укриття:\n")
        fun line(key: String, c: String) = when {
            key in g.bunkerRemoved -> "• ❌ $c (вилучено)"
            g.bunkerOwner[key] != null -> "• $c (привласнив ${owners[g.bunkerOwner[key]] ?: "?"})"
            else -> "• $c"
        }
        g.bunkerCards.forEachIndexed { i, c -> append(if (i < open) line("c$i", c) else "• 🔒 відкриється в ${i + 1}-му раунді").append('\n') }
        g.bunkerExtra.entries.sortedBy { it.key }.forEach { (k, c) -> append(line(k, c)).append('\n') }
    }
}.trimEnd()


/** Що зараз діє від зіграних карток. */
fun specialBanners(room: Room, g: Game): List<String> {
    fun n(id: String) = room.player(id)?.name ?: "?"
    val out = mutableListOf<String>()
    if (g.silenceRound == g.round && g.phase in setOf("reveal", "discuss")) out += "🤫 ${Specials.title("silence")}: до голосування лише жести й пантоміма"
    g.forcedCat?.let { fc -> if (g.forcedRound == g.round) out += "🎯 ${Specials.title("precise")}: відкривайте «${categoryLabel(fc)}», якщо вона ще закрита" }
    g.mods.filter { it.round == g.round && (it.vote == -1 || it.vote == g.voteNo) }.forEach { m ->
        out += when (m.type) {
            "mul" -> "📁 ${Specials.title("kompromat")}: голоси проти ${n(m.target)} ×2"
            "ignore" -> "🚫 Голос ${n(m.who)} не враховується"
            "loud" -> "📢 Голос ${n(m.who)} рахується як два"
            "friend" -> "🤝 ${n(m.who)} не голосує проти ${n(m.target)}"
            else -> return@forEach
        }
    }
    g.extra.forEach { (id, k) -> out += "⚫ ${Specials.title("black_mark")}: ${n(id)} отримує +$k у голосуванні" }
    if (g.banned.isNotEmpty() && g.phase == "vote") out += "🔁 ${Specials.title("plan_b")}: кожен обирає іншого кандидата, ніж минулого разу"
    return out
}
