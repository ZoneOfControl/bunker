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
            miracle != null -> "${miracle.name} вагітний завдяки «Непорочному зачаттю» — рід продовжиться. Перемога!"
            Logic.hasCouple(survivors) -> "В укритті є чоловік і жінка — рід можна продовжити. Перемога!" +
                "\nЯкщо вік, безплідність чи інше викликає сумнів — вирішіть обговоренням, голосуванням або монеткою."
            else -> "В укритті немає пари різної статі — рід не продовжиться. Поразка."
        }
    }

    const val RULES = "Сталася катастрофа. Місць в укритті вдвічі менше, ніж персонажів. Гра триває 5 раундів.\n\n" +
        "• Кожен отримує таємні картки: професія, біологія, здоров'я, хобі, багаж, факт і (якщо увімкнено) фобія.\n" +
        "• Особливі умови (якщо увімкнено): таємна картка з ефектом, яку можна зіграти будь-коли, навіть після вигнання.\n" +
        "• На початку раунду відкривається нова картка укриття (усього 5).\n" +
        "• Щораунду кожен відкриває одну картку (у 1-му — професію) і переконує інших, що він потрібен в укритті.\n" +
        "• З 2-го раунду — 0–2 голосування за раунд (за таблицею з інструкції). Нічия — хвилина на захист і переголосування між лідерами, знову нічия — жереб.\n" +
        "• Вигнанець одразу відкриває всі картки, але далі голосує разом з усіма.\n" +
        "• Після 5 раундів ті, хто лишився, потрапляють в укриття. Ціль «Порятунок» (до 7 персонажів): потрапити в укриття. " +
        "«Відродження» (8+): серед тих, хто в укритті, має бути пара, що продовжить рід.\n" +
        "• Удвох чи втрьох кожен грає двома персонажами.\n\n" +
        "Спілкуйтеся голосом у Discord/Telegram — додаток веде гру сам."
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
    if (g.silenceRound == g.round && g.phase in setOf("reveal", "discuss")) out += "🤫 Мовчання: до голосування лише жести й пантоміма"
    g.forcedCat?.let { fc -> if (g.forcedRound == g.round) out += "🎯 Влучний запит: відкривайте «${categoryLabel(fc)}», якщо вона ще закрита" }
    g.mods.filter { it.round == g.round && (it.vote == -1 || it.vote == g.voteNo) }.forEach { m ->
        out += when (m.type) {
            "mul" -> "📁 Компромат: голоси проти ${n(m.target)} ×2"
            "ignore" -> "🚫 Голос ${n(m.who)} не враховується"
            "loud" -> "📢 Голос ${n(m.who)} рахується як два"
            "friend" -> "🤝 ${n(m.who)} не голосує проти ${n(m.target)}"
            "immune" -> "🛡️ Голоси проти ${n(m.who)} не враховуються"
            "redirect" -> "↪️ Голоси проти ${n(m.who)} переходять на ${n(m.target)}"
            else -> return@forEach
        }
    }
    g.extra.forEach { (id, k) -> out += "⚫ ${n(id)} отримує +$k у голосуванні" }
    if (g.banned.isNotEmpty() && g.phase == "vote") out += "🔁 План Б: кожен обирає іншого кандидата, ніж минулого разу"
    return out
}
