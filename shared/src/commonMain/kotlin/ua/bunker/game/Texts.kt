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
                tr("Revealing cards", "Відкриття карток", "Открытие карт", "Karten aufdecken", "Revelar cartas", "Scoprire le carte", "Revelar cartas"),
                (if (g.round == 1) tr(
                    "In round 1 everyone reveals their profession. Explain why the shelter needs you (≈30 s).",
                    "У 1-му раунді всі відкривають професію. Розкажи, чому ти потрібен в укритті (≈30 с).",
                    "В 1-м раунде все открывают профессию. Расскажи, почему ты нужен в убежище (≈30 с).",
                    "In Runde 1 decken alle ihren Beruf auf. Erkläre, warum der Schutzraum dich braucht (≈30 s).",
                    "En la ronda 1 todos revelan su profesión. Explica por qué el refugio te necesita (≈30 s).",
                    "Nel 1° round tutti scoprono la professione. Spiega perché il rifugio ha bisogno di te (≈30 s).",
                    "Na 1ª rodada todos revelam a profissão. Explique por que o abrigo precisa de você (≈30 s).")
                else tr(
                    "Reveal one card of your choice and explain why the shelter needs you (≈30 s).",
                    "Відкрий одну картку на вибір і поясни, чому ти потрібен в укритті (≈30 с).",
                    "Открой одну карту на выбор и объясни, почему ты нужен в убежище (≈30 с).",
                    "Decke eine Karte deiner Wahl auf und erkläre, warum der Schutzraum dich braucht (≈30 s).",
                    "Revela una carta a tu elección y explica por qué el refugio te necesita (≈30 s).",
                    "Scopri una carta a scelta e spiega perché il rifugio ha bisogno di te (≈30 s).",
                    "Revele uma carta à sua escolha e explique por que o abrigo precisa de você (≈30 s).")) +
                    if (alive.size < room.players.size) tr(" Exiles don't reveal cards.", " Вигнанці карток не відкривають.", " Изгнанники карты не открывают.",
                        " Verbannte decken keine Karten auf.", " Los desterrados no revelan cartas.", " Gli esiliati non scoprono carte.", " Exilados não revelam cartas.") else "",
                alive.filter { Logic.mustReveal(it, g) },
            )
            "discuss" -> Triple(
                tr("Discussion", "Обговорення", "Обсуждение", "Diskussion", "Debate", "Discussione", "Discussão"),
                when {
                    left > 0 -> tr("General discussion (≈1 min): propose candidates for exile. Then the vote", "Загальне обговорення (≈1 хв): пропонуйте кандидатів на вигнання. Потім голосування",
                        "Общее обсуждение (≈1 мин): предлагайте кандидатов на изгнание. Потом голосование", "Allgemeine Diskussion (≈1 Min.): schlagt Kandidaten für die Verbannung vor. Dann die Abstimmung",
                        "Debate general (≈1 min): proponed candidatos al destierro. Después, la votación", "Discussione generale (≈1 min): proponete i candidati all'esilio. Poi la votazione",
                        "Discussão geral (≈1 min): proponham candidatos ao exílio. Depois a votação") +
                        (if (left > 1) tr(" — there are $left this round.", " — у цьому раунді їх $left.", " — в этом раунде их $left.", " — in dieser Runde $left.",
                            ": esta ronda hay $left.", ": in questo round sono $left.", " — nesta rodada são $left.") else ".")
                    g.round >= Logic.ROUNDS -> tr("This is the last round. After the discussion — the final.", "Це останній раунд. Після обговорення — фінал.", "Это последний раунд. После обсуждения — финал.",
                        "Das ist die letzte Runde. Nach der Diskussion folgt das Finale.", "Es la última ronda. Tras el debate llega la final.", "È l'ultimo round. Dopo la discussione, la finale.", "Esta é a última rodada. Depois da discussão, a final.")
                    else -> tr("No vote this round. When everyone is ready — next round.", "У цьому раунді голосування немає. Коли всі готові — наступний раунд.", "В этом раунде голосования нет. Когда все готовы — следующий раунд.",
                        "In dieser Runde gibt es keine Abstimmung. Wenn alle bereit sind — nächste Runde.", "Esta ronda no hay votación. Cuando todos estén listos, siguiente ronda.",
                        "In questo round non si vota. Quando tutti sono pronti, round successivo.", "Nesta rodada não há votação. Quando todos estiverem prontos, próxima rodada.")
                },
                Logic.waitingReady(room, g),
            )
            "vote" -> {
                val names = g.candidates.mapNotNull { room.player(it)?.name }.joinToString()
                Triple(
                    if (g.revote) tr("Revote", "Переголосування", "Переголосование", "Neuabstimmung", "Nueva votación", "Nuova votazione", "Nova votação")
                    else tr("Vote", "Голосування", "Голосование", "Abstimmung", "Votación", "Votazione", "Votação"),
                    (if (g.revote) tr("A tie! Vote again, only between: $names. If it's a tie again — lots will decide.",
                        "Нічия! Голосуйте ще раз лише між: $names. Якщо знову нічия — вирішить жереб.",
                        "Ничья! Голосуйте ещё раз только между: $names. Если снова ничья — решит жребий.",
                        "Gleichstand! Stimmt noch einmal ab, nur zwischen: $names. Bei erneutem Gleichstand entscheidet das Los.",
                        "¡Empate! Votad otra vez solo entre: $names. Si vuelve a haber empate, decidirá el sorteo.",
                        "Parità! Votate di nuovo solo tra: $names. Se è ancora parità, decide il sorteggio.",
                        "Empate! Votem de novo só entre: $names. Se empatar de novo, o sorteio decide.")
                    else tr("Choose whom to exile (button next to the player).", "Обери, кого вигнати (кнопка біля гравця).", "Выбери, кого изгнать (кнопка рядом с игроком).",
                        "Wähle, wen du verbannen willst (Knopf neben dem Spieler).", "Elige a quién desterrar (botón junto al jugador).", "Scegli chi esiliare (pulsante accanto al giocatore).",
                        "Escolha quem exilar (botão ao lado do jogador).")) +
                        tr(" Everyone votes, exiles too.", " Голосують усі, вигнанці теж.", " Голосуют все, изгнанники тоже.", " Alle stimmen ab, auch Verbannte.",
                            " Votan todos, también los desterrados.", " Votano tutti, anche gli esiliati.", " Todos votam, inclusive os exilados."),
                    Logic.waitingVoters(room, g),
                )
            }
            "result" -> {
                val out = g.lastOut?.let { room.player(it)?.name }
                Triple(
                    tr("Result", "Результат", "Результат", "Ergebnis", "Resultado", "Risultato", "Resultado"),
                    (if (out != null) tr("$out is exiled and reveals all their cards.", "$out стає вигнанцем і відкриває всі картки.", "$out становится изгнанником и открывает все карты.",
                        "$out wird verbannt und deckt alle Karten auf.", "$out queda desterrado y revela todas sus cartas.", "$out viene esiliato e scopre tutte le carte.", "$out é exilado e revela todas as cartas.")
                    else tr("Nobody was exiled this time.", "Цього разу ніхто не вигнаний.", "В этот раз никто не изгнан.", "Diesmal wurde niemand verbannt.", "Esta vez no se desterró a nadie.", "Questa volta nessuno è stato esiliato.", "Desta vez ninguém foi exilado.")) +
                        if (left > 0) tr(" Next — one more vote.", " Далі — ще одне голосування.", " Дальше — ещё одно голосование.", " Als Nächstes — noch eine Abstimmung.",
                            " A continuación, otra votación.", " Poi un'altra votazione.", " Em seguida, mais uma votação.") else "",
                    Logic.waitingReady(room, g),
                )
            }
            else -> Triple("", "", emptyList())
        }
    }

    /** Результат цілі гри у фіналі: (перемога?, текст). */
    fun goal(g: Game, survivors: List<Player>): Pair<Boolean, String> {
        val revival = g.goal == "revival"
        val miracle = survivors.firstOrNull { it.id == g.miracle }
        return Logic.goalReached(g, survivors) to when {
            !revival -> tr("Everyone who made it into the shelter has won!", "Усі, хто потрапив в укриття, перемогли!", "Все, кто попал в убежище, победили!",
                "Alle, die es in den Schutzraum geschafft haben, haben gewonnen!", "¡Todos los que entraron en el refugio han ganado!", "Tutti quelli entrati nel rifugio hanno vinto!", "Todos que entraram no abrigo venceram!")
            miracle != null -> { val m = miracle.name
                tr("$m is pregnant thanks to «Immaculate conception» — the human race will go on. Victory!", "$m вагітний завдяки «Непорочному зачаттю» — рід продовжиться. Перемога!",
                    "$m беременен благодаря «Непорочному зачатию» — род продолжится. Победа!", "$m ist dank „Unbefleckter Empfängnis“ schwanger — die Menschheit geht weiter. Sieg!",
                    "$m está embarazado gracias a la «Inmaculada concepción»: la especie continuará. ¡Victoria!", "$m è incinto grazie all'«Immacolata concezione»: la specie continuerà. Vittoria!",
                    "$m está grávido graças à «Imaculada conceição» — a espécie vai continuar. Vitória!") }
            Logic.hasCouple(survivors) -> tr(
                "There's a man and a woman in the shelter — the human race can go on. Victory!\nIf age, infertility or anything else is in doubt — settle it by discussion, a vote or a coin toss.",
                "В укритті є чоловік і жінка — рід можна продовжити. Перемога!\nЯкщо вік, безплідність чи інше викликає сумнів — вирішіть обговоренням, голосуванням або монеткою.",
                "В убежище есть мужчина и женщина — род можно продолжить. Победа!\nЕсли возраст, бесплодие или что-то ещё вызывает сомнения — решите обсуждением, голосованием или монеткой.",
                "Im Schutzraum sind ein Mann und eine Frau — die Menschheit kann weitergehen. Sieg!\nWenn Alter, Unfruchtbarkeit oder anderes zweifelhaft ist — entscheidet per Diskussion, Abstimmung oder Münzwurf.",
                "En el refugio hay un hombre y una mujer: la especie puede continuar. ¡Victoria!\nSi la edad, la esterilidad u otra cosa genera dudas, decididlo debatiendo, votando o a cara o cruz.",
                "Nel rifugio ci sono un uomo e una donna: la specie può continuare. Vittoria!\nSe età, sterilità o altro sono in dubbio, decidete con una discussione, una votazione o lanciando una moneta.",
                "No abrigo há um homem e uma mulher — a espécie pode continuar. Vitória!\nSe a idade, a esterilidade ou outra coisa gerar dúvida, decidam conversando, votando ou no cara ou coroa.")
            else -> tr("There's no mixed-sex couple in the shelter — the human race won't go on. Defeat.", "В укритті немає пари різної статі — рід не продовжиться. Поразка.",
                "В убежище нет пары разного пола — род не продолжится. Поражение.", "Im Schutzraum gibt es kein gemischtes Paar — die Menschheit endet. Niederlage.",
                "En el refugio no hay una pareja de distinto sexo: la especie no continuará. Derrota.", "Nel rifugio non c'è una coppia di sesso diverso: la specie non continuerà. Sconfitta.",
                "No abrigo não há um casal de sexos diferentes — a espécie não vai continuar. Derrota.")
        }
    }

    val RULES: String get() = tr(
        "A catastrophe has happened. The shelter has half as many places as there are characters. The game lasts 5 rounds.\n\n" +
            "• Everyone gets secret cards: profession, biology, health, hobby, baggage, fact and (if enabled) phobia.\n" +
            "• Special conditions (if enabled): a secret card with an effect that can be played at any time, even after exile.\n" +
            "• At the start of each round a new shelter card is revealed (5 in total).\n" +
            "• Each round everyone reveals one card (in round 1 — the profession) and convinces the others the shelter needs them.\n" +
            "• From round 2 — 0–2 votes per round (as in the rulebook table). A tie — a minute to defend and a revote between the leaders; another tie — lots decide.\n" +
            "• An exile reveals all their cards at once but keeps voting with everyone.\n" +
            "• After 5 rounds those who remain get into the shelter. «Rescue» goal (up to 7 characters): get into the shelter. " +
            "«Revival» (8+): the shelter must have a couple to continue the human race.\n" +
            "• With two or three players everyone plays two characters.\n\n" +
            "Talk by voice in Discord/Telegram — the app runs the game itself.",
        "Сталася катастрофа. Місць в укритті вдвічі менше, ніж персонажів. Гра триває 5 раундів.\n\n" +
            "• Кожен отримує таємні картки: професія, біологія, здоров'я, хобі, багаж, факт і (якщо увімкнено) фобія.\n" +
            "• Особливі умови (якщо увімкнено): таємна картка з ефектом, яку можна зіграти будь-коли, навіть після вигнання.\n" +
            "• На початку раунду відкривається нова картка укриття (усього 5).\n" +
            "• Щораунду кожен відкриває одну картку (у 1-му — професію) і переконує інших, що він потрібен в укритті.\n" +
            "• З 2-го раунду — 0–2 голосування за раунд (за таблицею з інструкції). Нічия — хвилина на захист і переголосування між лідерами, знову нічия — жереб.\n" +
            "• Вигнанець одразу відкриває всі картки, але далі голосує разом з усіма.\n" +
            "• Після 5 раундів ті, хто лишився, потрапляють в укриття. Ціль «Порятунок» (до 7 персонажів): потрапити в укриття. " +
            "«Відродження» (8+): серед тих, хто в укритті, має бути пара, що продовжить рід.\n" +
            "• Удвох чи втрьох кожен грає двома персонажами.\n\n" +
            "Спілкуйтеся голосом у Discord/Telegram — додаток веде гру сам.",
        "Случилась катастрофа. Мест в убежище вдвое меньше, чем персонажей. Игра длится 5 раундов.\n\n" +
            "• Каждый получает тайные карты: профессия, биология, здоровье, хобби, багаж, факт и (если включено) фобия.\n" +
            "• Особые условия (если включено): тайная карта с эффектом, которую можно сыграть когда угодно, даже после изгнания.\n" +
            "• В начале раунда открывается новая карта убежища (всего 5).\n" +
            "• Каждый раунд каждый открывает одну карту (в 1-м — профессию) и убеждает остальных, что он нужен в убежище.\n" +
            "• Со 2-го раунда — 0–2 голосования за раунд (по таблице из инструкции). Ничья — минута на защиту и переголосование между лидерами, снова ничья — жребий.\n" +
            "• Изгнанник сразу открывает все карты, но продолжает голосовать вместе со всеми.\n" +
            "• После 5 раундов оставшиеся попадают в убежище. Цель «Спасение» (до 7 персонажей): попасть в убежище. " +
            "«Возрождение» (8+): среди попавших в убежище должна быть пара, которая продолжит род.\n" +
            "• Вдвоём или втроём каждый играет двумя персонажами.\n\n" +
            "Общайтесь голосом в Discord/Telegram — приложение ведёт игру само.",
        "Eine Katastrophe ist passiert. Der Schutzraum hat halb so viele Plätze wie es Figuren gibt. Das Spiel dauert 5 Runden.\n\n" +
            "• Jeder bekommt geheime Karten: Beruf, Biologie, Gesundheit, Hobby, Gepäck, Fakt und (falls aktiviert) Phobie.\n" +
            "• Sonderbedingungen (falls aktiviert): eine geheime Karte mit Effekt, die jederzeit gespielt werden kann, sogar nach der Verbannung.\n" +
            "• Zu Beginn jeder Runde wird eine neue Schutzraumkarte aufgedeckt (insgesamt 5).\n" +
            "• Jede Runde deckt jeder eine Karte auf (in Runde 1 den Beruf) und überzeugt die anderen, dass der Schutzraum ihn braucht.\n" +
            "• Ab Runde 2 gibt es 0–2 Abstimmungen pro Runde (laut Tabelle der Anleitung). Gleichstand — eine Minute Verteidigung und Neuabstimmung zwischen den Führenden; erneuter Gleichstand — das Los.\n" +
            "• Ein Verbannter deckt sofort alle Karten auf, stimmt aber weiter mit ab.\n" +
            "• Nach 5 Runden kommen die Übriggebliebenen in den Schutzraum. Ziel „Rettung“ (bis 7 Figuren): in den Schutzraum kommen. " +
            "„Wiedergeburt“ (8+): im Schutzraum muss ein Paar sein, das die Menschheit fortführt.\n" +
            "• Zu zweit oder zu dritt spielt jeder zwei Figuren.\n\n" +
            "Sprecht per Sprachchat in Discord/Telegram — die App leitet das Spiel selbst.",
        "Ha ocurrido una catástrofe. El refugio tiene la mitad de plazas que personajes. La partida dura 5 rondas.\n\n" +
            "• Cada uno recibe cartas secretas: profesión, biología, salud, afición, equipaje, hecho y (si está activado) fobia.\n" +
            "• Condiciones especiales (si están activadas): una carta secreta con un efecto que se puede jugar en cualquier momento, incluso tras el destierro.\n" +
            "• Al empezar cada ronda se revela una nueva carta de refugio (5 en total).\n" +
            "• Cada ronda todos revelan una carta (en la 1.ª, la profesión) y convencen a los demás de que el refugio los necesita.\n" +
            "• Desde la ronda 2 hay 0–2 votaciones por ronda (según la tabla del reglamento). Empate: un minuto de defensa y nueva votación entre los más votados; otro empate: sorteo.\n" +
            "• El desterrado revela todas sus cartas al instante, pero sigue votando con los demás.\n" +
            "• Tras 5 rondas, los que quedan entran en el refugio. Objetivo «Salvación» (hasta 7 personajes): entrar en el refugio. " +
            "«Renacimiento» (8+): en el refugio debe haber una pareja que continúe la especie.\n" +
            "• Con dos o tres jugadores, cada uno lleva dos personajes.\n\n" +
            "Hablad por voz en Discord/Telegram: la app dirige la partida sola.",
        "È avvenuta una catastrofe. Nel rifugio ci sono la metà dei posti rispetto ai personaggi. La partita dura 5 round.\n\n" +
            "• Ognuno riceve carte segrete: professione, biologia, salute, hobby, bagaglio, fatto e (se attivata) fobia.\n" +
            "• Condizioni speciali (se attivate): una carta segreta con un effetto che si può giocare in qualsiasi momento, anche dopo l'esilio.\n" +
            "• All'inizio di ogni round si scopre una nuova carta rifugio (5 in tutto).\n" +
            "• A ogni round ognuno scopre una carta (nel 1° la professione) e convince gli altri che il rifugio ha bisogno di lui.\n" +
            "• Dal 2° round, 0–2 votazioni per round (secondo la tabella del regolamento). Parità: un minuto di difesa e nuova votazione tra i più votati; ancora parità: sorteggio.\n" +
            "• L'esiliato scopre subito tutte le carte, ma continua a votare con gli altri.\n" +
            "• Dopo 5 round chi è rimasto entra nel rifugio. Obiettivo «Salvezza» (fino a 7 personaggi): entrare nel rifugio. " +
            "«Rinascita» (8+): nel rifugio ci deve essere una coppia che prosegua la specie.\n" +
            "• In due o in tre ognuno gioca con due personaggi.\n\n" +
            "Parlate a voce su Discord/Telegram: l'app conduce la partita da sola.",
        "Aconteceu uma catástrofe. O abrigo tem metade das vagas em relação aos personagens. O jogo dura 5 rodadas.\n\n" +
            "• Cada um recebe cartas secretas: profissão, biologia, saúde, hobby, bagagem, fato e (se ativada) fobia.\n" +
            "• Condições especiais (se ativadas): uma carta secreta com efeito que pode ser jogada a qualquer momento, até depois do exílio.\n" +
            "• No início de cada rodada é revelada uma nova carta de abrigo (5 no total).\n" +
            "• A cada rodada todos revelam uma carta (na 1ª, a profissão) e convencem os outros de que o abrigo precisa deles.\n" +
            "• A partir da 2ª rodada, 0–2 votações por rodada (pela tabela do manual). Empate: um minuto de defesa e nova votação entre os líderes; novo empate: sorteio.\n" +
            "• O exilado revela todas as cartas na hora, mas continua votando com os outros.\n" +
            "• Depois de 5 rodadas, quem sobrou entra no abrigo. Objetivo «Salvação» (até 7 personagens): entrar no abrigo. " +
            "«Renascimento» (8+): no abrigo deve haver um casal que continue a espécie.\n" +
            "• Em dois ou três, cada um joga com dois personagens.\n\n" +
            "Conversem por voz no Discord/Telegram — o app conduz o jogo sozinho.",
    )
}

/** Опис укриття: базові умови + відкриті картки укриття (по одній за раунд). */
fun bunkerText(g: Game, all: Boolean = false, owners: Map<String, String> = emptyMap()): String = buildString {
    g.bunker.forEach { append("• ").append(Code.show(it)).append('\n') }
    if (g.bunkerCards.isNotEmpty()) {
        val open = if (all) g.bunkerCards.size else g.round.coerceAtMost(g.bunkerCards.size)
        append("\n").append(tr("Shelter cards:", "Картки укриття:", "Карты убежища:", "Schutzraumkarten:", "Cartas de refugio:", "Carte rifugio:", "Cartas de abrigo:")).append('\n')
        fun line(key: String, code: String): String {
            val c = Code.show(code)
            return when {
                key in g.bunkerRemoved -> "• ❌ $c " + tr("(removed)", "(вилучено)", "(убрана)", "(entfernt)", "(eliminada)", "(eliminata)", "(retirada)")
                g.bunkerOwner[key] != null -> { val o = owners[g.bunkerOwner[key]] ?: "?"
                    "• $c " + tr("(claimed by $o)", "(привласнив $o)", "(присвоил $o)", "(angeeignet von $o)", "(se la quedó $o)", "(presa da $o)", "(ficou com $o)") }
                else -> "• $c"
            }
        }
        g.bunkerCards.forEachIndexed { i, c ->
            val r = i + 1
            append(if (i < open) line("c$i", c) else "• 🔒 " + tr("opens in round $r", "відкриється в $r-му раунді", "откроется в $r-м раунде", "wird in Runde $r aufgedeckt",
                "se revela en la ronda $r", "si scopre nel round $r", "abre na rodada $r")).append('\n')
        }
        g.bunkerExtra.entries.sortedBy { it.key }.forEach { (k, c) -> append(line(k, c)).append('\n') }
    }
}.trimEnd()


/** Що зараз діє від зіграних карток. */
fun specialBanners(room: Room, g: Game): List<String> {
    fun n(id: String) = room.player(id)?.name ?: "?"
    val out = mutableListOf<String>()
    if (g.silenceRound == g.round && g.phase in setOf("reveal", "discuss")) out += tr("🤫 Silence: only gestures and mime until the vote", "🤫 Мовчання: до голосування лише жести й пантоміма",
        "🤫 Молчание: до голосования только жесты и пантомима", "🤫 Schweigen: bis zur Abstimmung nur Gesten und Pantomime", "🤫 Silencio: solo gestos y mímica hasta la votación",
        "🤫 Silenzio: solo gesti e mimica fino alla votazione", "🤫 Silêncio: só gestos e mímica até a votação")
    g.forcedCat?.let { fc -> if (g.forcedRound == g.round) { val c = categoryLabel(fc)
        out += tr("🎯 Pointed question: reveal «$c» if it's still hidden", "🎯 Влучний запит: відкривайте «$c», якщо вона ще закрита", "🎯 Точный запрос: открывайте «$c», если она ещё закрыта",
            "🎯 Gezielte Frage: deckt „$c“ auf, falls noch verdeckt", "🎯 Pregunta directa: revelad «$c» si sigue oculta", "🎯 Domanda mirata: scoprite «$c» se è ancora coperta", "🎯 Pergunta certeira: revelem «$c» se ainda estiver oculta") } }
    g.mods.filter { it.round == g.round && (it.vote == -1 || it.vote == g.voteNo) }.forEach { m ->
        val w = n(m.who); val t = n(m.target)
        out += when (m.type) {
            "mul" -> tr("📁 Dirt file: votes against $t ×2", "📁 Компромат: голоси проти $t ×2", "📁 Компромат: голоса против $t ×2", "📁 Kompromat: Stimmen gegen $t ×2", "📁 Trapos sucios: votos contra $t ×2", "📁 Dossier: voti contro $t ×2", "📁 Dossiê: votos contra $t ×2")
            "ignore" -> tr("🚫 $w's vote doesn't count", "🚫 Голос $w не враховується", "🚫 Голос $w не учитывается", "🚫 Die Stimme von $w zählt nicht", "🚫 El voto de $w no cuenta", "🚫 Il voto di $w non conta", "🚫 O voto de $w não conta")
            "loud" -> tr("📢 $w's vote counts as two", "📢 Голос $w рахується як два", "📢 Голос $w считается за два", "📢 Die Stimme von $w zählt doppelt", "📢 El voto de $w cuenta doble", "📢 Il voto di $w conta doppio", "📢 O voto de $w vale por dois")
            "friend" -> tr("🤝 $w doesn't vote against $t", "🤝 $w не голосує проти $t", "🤝 $w не голосует против $t", "🤝 $w stimmt nicht gegen $t", "🤝 $w no vota contra $t", "🤝 $w non vota contro $t", "🤝 $w não vota contra $t")
            "immune" -> tr("🛡️ Votes against $w don't count", "🛡️ Голоси проти $w не враховуються", "🛡️ Голоса против $w не учитываются", "🛡️ Stimmen gegen $w zählen nicht", "🛡️ Los votos contra $w no cuentan", "🛡️ I voti contro $w non contano", "🛡️ Os votos contra $w não contam")
            "redirect" -> tr("↪️ Votes against $w go to $t", "↪️ Голоси проти $w переходять на $t", "↪️ Голоса против $w переходят на $t", "↪️ Stimmen gegen $w gehen an $t", "↪️ Los votos contra $w pasan a $t", "↪️ I voti contro $w passano a $t", "↪️ Os votos contra $w passam para $t")
            else -> return@forEach
        }
    }
    g.extra.forEach { (id, k) -> val w = n(id)
        out += tr("⚫ $w gets +$k in the vote", "⚫ ${w} отримує +$k у голосуванні", "⚫ $w получает +$k в голосовании", "⚫ $w bekommt +$k bei der Abstimmung", "⚫ $w recibe +$k en la votación", "⚫ $w riceve +$k nella votazione", "⚫ $w recebe +$k na votação") }
    if (g.banned.isNotEmpty() && g.phase == "vote") out += tr("🔁 Plan B: everyone picks a different candidate than last time", "🔁 План Б: кожен обирає іншого кандидата, ніж минулого разу",
        "🔁 План Б: каждый выбирает другого кандидата, чем в прошлый раз", "🔁 Plan B: jeder wählt einen anderen Kandidaten als beim letzten Mal", "🔁 Plan B: cada uno elige a un candidato distinto al de la vez anterior",
        "🔁 Piano B: ognuno sceglie un candidato diverso dalla volta scorsa", "🔁 Plano B: cada um escolhe um candidato diferente da última vez")
    return out
}

/** Журнал гри поточною мовою. */
fun Room.logLines(): List<String> = game?.log?.map { LogText.render(it, this) } ?: emptyList()

/** Чи це запис про зіграну картку (для звуку). */
fun isCardLog(e: String?) = e != null && (e.startsWith("🃏") || e.startsWith(LogText.P + "sp|"))

/** Назва катастрофи та її опис поточною мовою. */
val Game.catastropheTitle: String get() = Code.show(catastrophe)
val Game.catastropheDescription: String get() = Code.catastropheText(this)

/** Назва гри поточною мовою. */
val appName: String get() = tr("Shelter No. 17", "Укриття №17", "Убежище №17", "Schutzraum Nr. 17", "Refugio n.º 17", "Rifugio n. 17", "Abrigo nº 17")

/** Підпис таймера: ключ («speech», «defense», «discuss») або текст зі старих версій. */
fun timerName(label: String): String = when (label) {
    "speech" -> tr("Speech", "Виступ", "Выступление", "Rede", "Discurso", "Discorso", "Fala")
    "defense" -> tr("Defence", "Захист", "Защита", "Verteidigung", "Defensa", "Difesa", "Defesa")
    "discuss" -> tr("Discussion", "Обговорення", "Обсуждение", "Diskussion", "Debate", "Discussione", "Discussão")
    else -> label
}

/** Запрошення в кімнату для друзів. */
fun inviteText(room: Room): String {
    val g = appName; val code = room.code; val name = room.title
    return if (name.isNotBlank()) tr(
        "Come play «$g» in the room «$name»! Room code: $code",
        "Заходь грати в «$g» у кімнату «$name»! Код кімнати: $code",
        "Заходи играть в «$g» в комнату «$name»! Код комнаты: $code",
        "Komm und spiel „$g“ im Raum „$name“! Raumcode: $code",
        "¡Ven a jugar a «$g» en la sala «$name»! Código de la sala: $code",
        "Vieni a giocare a «$g» nella stanza «$name»! Codice stanza: $code",
        "Vem jogar «$g» na sala «$name»! Código da sala: $code",
    ) else tr(
        "Come play «$g»! Room code: $code",
        "Заходь грати в «$g»! Код кімнати: $code",
        "Заходи играть в «$g»! Код комнаты: $code",
        "Komm und spiel „$g“! Raumcode: $code",
        "¡Ven a jugar a «$g»! Código de la sala: $code",
        "Vieni a giocare a «$g»! Codice stanza: $code",
        "Vem jogar «$g»! Código da sala: $code",
    )
}
