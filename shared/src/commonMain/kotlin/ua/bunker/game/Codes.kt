package ua.bunker.game

/**
 * Картки, умови укриття, назва кімнати й журнал зберігаються у Firebase не текстом, а кодами
 * («~prof:12», «~bio:f27p», «~L:exile|id|votes|3»). Кожен гравець бачить їх своєю мовою.
 * Старі кімнати з українським текстом показуються як є.
 */
object Code {
    const val P = "~"

    fun card(cat: String, i: Int) = "$P$cat:$i"
    fun health(i: Int, sev: Int?) = "${P}health:$i" + (sev?.let { ":$it" } ?: "")
    fun bio(b: Bio) = "${P}bio:" + (if (b.male) "m" else "f") + b.age + (if (b.sterile) "s" else "") + (if (b.pregnant) "p" else "")
    fun area(m2: Int) = "${P}area:$m2"
    fun room(adj: Int, noun: Int) = "${P}room:$adj:$noun"

    fun isCode(v: String?) = v != null && v.startsWith(P) && !v.startsWith(LogText.P)

    private fun parts(v: String) = v.removePrefix(P).split(':')

    /** Категорія коду («prof», «bio» …) або null для звичайного тексту. */
    fun kind(v: String?): String? = if (isCode(v)) parts(v!!)[0] else null
    fun index(v: String?): Int? = if (isCode(v)) parts(v!!).getOrNull(1)?.toIntOrNull() else null

    /** Текст картки поточною мовою. */
    fun show(v: String?): String = showIn(v, I18n.lang)

    /** Текст українською — для правил і малюнків, що зав'язані на українські назви. */
    fun uk(v: String?): String = showIn(v, Lang.UK)

    fun showIn(v: String?, lang: Lang): String {
        if (v == null) return ""
        if (!isCode(v)) return v
        Packs.text(v, lang)?.let { return it }
        val p = parts(v)
        val d = DeckText.of(lang)
        val i = p.getOrNull(1)?.toIntOrNull()
        fun <T> List<T>.at(k: Int?) = k?.let { getOrNull(it) }
        return when (p[0]) {
            "prof" -> d.professions.at(i)
            "hobby" -> d.hobbies.at(i)
            "phobia" -> d.phobias.at(i)
            "bag" -> d.baggage.at(i)
            "fact" -> d.facts.at(i)
            "bf" -> d.bunkerFeatures.at(i)
            "cat" -> d.catastrophes.at(i)?.first
            "health" -> d.health.at(i)?.let { base ->
                val sev = p.getOrNull(2)?.toIntOrNull()?.let { d.severities.getOrNull(it) }
                if (sev != null) "$base ($sev)" else base
            }
            "bio" -> Bio.parse(v)?.let { bioText(it, lang) }
            "area" -> withLang(lang) { tr("Area: ${p[1]} m²", "Площа: ${p[1]} м²", "Площадь: ${p[1]} м²", "Fläche: ${p[1]} m²", "Superficie: ${p[1]} m²", "Superficie: ${p[1]} m²", "Área: ${p[1]} m²") }
            "stay" -> d.stayDurations.at(i)?.let { s -> withLang(lang) { tr("Stay in the shelter: $s", "Перебувати в укритті: $s", "Находиться в убежище: $s", "Aufenthalt im Bunker: $s", "Tiempo en el refugio: $s", "Permanenza nel rifugio: $s", "Tempo no abrigo: $s") } }
            "food" -> d.foodSupplies.at(i)?.let { s -> withLang(lang) { tr("Food supply: $s", "Запас їжі: $s", "Запас еды: $s", "Essensvorrat: $s", "Reserva de comida: $s", "Scorta di cibo: $s", "Estoque de comida: $s") } }
            "room" -> {
                val a = d.roomAdjectives.at(i); val n = d.roomNouns.at(p.getOrNull(2)?.toIntOrNull())
                if (a == null || n == null) null else if (d.nounFirst) "$n $a" else "$a $n"
            }
            else -> null
        } ?: v
    }

    /** Опис катастрофи поточною мовою (у старих кімнатах — збережений текст). */
    fun catastropheText(g: Game): String =
        if (kind(g.catastrophe) == "cat") DeckText.current.catastrophes.getOrNull(index(g.catastrophe) ?: -1)?.second ?: g.catastropheText
        else g.catastropheText

    fun bioText(b: Bio, lang: Lang): String {
        val m = b.male; val a = b.age
        val (sex, years, sterile, pregnant) = when (lang) {
            Lang.UK -> listOf(if (m) "Чоловік" else "Жінка", "$a ${Cards.years(a)}", if (m) "безплідний" else "безплідна", if (m) "вагітний" else "вагітна")
            Lang.EN -> listOf(if (m) "Man" else "Woman", "$a years old", "infertile", "pregnant")
            Lang.RU -> listOf(if (m) "Мужчина" else "Женщина", "$a ${slav(a, "год", "года", "лет")}", if (m) "бесплодный" else "бесплодная", if (m) "беременный" else "беременная")
            Lang.DE -> listOf(if (m) "Mann" else "Frau", "$a Jahre", "unfruchtbar", "schwanger")
            Lang.ES -> listOf(if (m) "Hombre" else "Mujer", "$a años", "estéril", if (m) "embarazado" else "embarazada")
            Lang.IT -> listOf(if (m) "Uomo" else "Donna", "$a anni", "sterile", if (m) "incinto" else "incinta")
            Lang.PT -> listOf(if (m) "Homem" else "Mulher", "$a anos", "estéril", if (m) "grávido" else "grávida")
            Lang.ELF -> return Tengwar.write(bioText(b, Lang.EN))
        }
        return "$sex, $years" + (if (b.sterile) ", $sterile" else "") + (if (b.pregnant) ", $pregnant" else "")
    }

    private inline fun withLang(lang: Lang, block: () -> String): String {
        val old = I18n.lang
        I18n.lang = lang
        try { return block() } finally { I18n.lang = old }
    }
}

/** Назва категорії карток поточною мовою. */
fun categoryName(key: String): String = when (key) {
    "prof" -> tr("Profession", "Професія", "Профессия", "Beruf", "Profesión", "Professione", "Profissão")
    "bio" -> tr("Biology", "Біологія", "Биология", "Biologie", "Biología", "Biologia", "Biologia")
    "health" -> tr("Health", "Здоров'я", "Здоровье", "Gesundheit", "Salud", "Salute", "Saúde")
    "hobby" -> tr("Hobby", "Хобі", "Хобби", "Hobby", "Afición", "Hobby", "Hobby")
    "phobia" -> tr("Phobia", "Фобія", "Фобия", "Phobie", "Fobia", "Fobia", "Fobia")
    "bag" -> tr("Baggage", "Багаж", "Багаж", "Gepäck", "Equipaje", "Bagaglio", "Bagagem")
    "fact" -> tr("Fact", "Факт", "Факт", "Fakt", "Hecho", "Fatto", "Fato")
    SPECIAL -> tr("Special conditions", "Особливі умови", "Особые условия", "Sonderbedingungen", "Condiciones especiales", "Condizioni speciali", "Condições especiais")
    else -> key
}

/**
 * Журнал гри: записи «~L:ключ|аргумент|…». Аргументи — id персонажів, коди карток, числа,
 * тож кожен бачить журнал своєю мовою.
 */
object LogText {
    const val P = "~L:"

    fun entry(key: String, vararg args: Any?) = P + (listOf(key) + args.map { it?.toString() ?: "" }).joinToString("|")

    fun render(e: String, room: Room?): String {
        if (!e.startsWith(P)) return e
        val a = e.removePrefix(P).split('|')
        fun s(i: Int) = a.getOrElse(i) { "" }
        fun n(i: Int) = s(i).toIntOrNull() ?: 0
        fun name(id: String) = room?.player(id)?.name ?: "?"
        fun who(i: Int) = name(s(i))
        fun names(i: Int) = s(i).split(',').filter { it.isNotEmpty() }.joinToString { name(it) }
        fun card(i: Int) = Code.show(s(i))
        fun cards(i: Int) = s(i).split(',').filter { it.isNotEmpty() }.joinToString { Code.show(it) }
        return when (s(0)) {
            "start" -> {
                val seats = n(2); val total = n(3)
                val places = Logic.placesWord(seats)
                val chars = Logic.charsWord(total)
                val two = if (s(4) == "1") tr(" Everyone plays two characters.", " Кожен грає двома персонажами.", " Каждый играет двумя персонажами.",
                    " Jeder spielt zwei Figuren.", " Cada uno juega con dos personajes.", " Ognuno gioca con due personaggi.", " Cada um joga com dois personagens.") else ""
                val c = card(1); val goal = Logic.goalTitle(s(5))
                tr("The game has started: $c. The shelter has $seats $places for $total $chars.$two Goal: $goal.",
                    "Гра почалась: $c. В укритті $seats $places на $total $chars.$two Ціль: $goal.",
                    "Игра началась: $c. В убежище $seats $places на $total $chars.$two Цель: $goal.",
                    "Das Spiel hat begonnen: $c. Im Bunker gibt es $seats $places für $total $chars.$two Ziel: $goal.",
                    "Empieza la partida: $c. El refugio tiene $seats $places para $total $chars.$two Objetivo: $goal.",
                    "La partita è iniziata: $c. Nel rifugio ci sono $seats $places per $total $chars.$two Obiettivo: $goal.",
                    "O jogo começou: $c. O abrigo tem $seats $places para $total $chars.$two Objetivo: $goal.")
            }
            "round" -> {
                val r = n(1); val c = if (s(2).isEmpty()) "—" else card(2)
                tr("Round $r. Shelter card: $c", "Раунд $r. Картка укриття: $c", "Раунд $r. Карта убежища: $c", "Runde $r. Bunkerkarte: $c",
                    "Ronda $r. Carta de refugio: $c", "Round $r. Carta rifugio: $c", "Rodada $r. Carta de abrigo: $c")
            }
            "vote" -> {
                val r = n(1); val k = n(2); val total = n(3)
                val of = if (total > 1) tr(" $k of $total", " $k з $total", " $k из $total", " $k von $total", " $k de $total", " $k di $total", " $k de $total") else ""
                tr("Round $r: vote$of", "Раунд $r: голосування$of", "Раунд $r: голосование$of", "Runde $r: Abstimmung$of",
                    "Ronda $r: votación$of", "Round $r: votazione$of", "Rodada $r: votação$of")
            }
            "second" -> {
                val r = n(1)
                tr("Round $r: second vote — discussion first", "Раунд $r: друге голосування — спершу обговорення", "Раунд $r: второе голосование — сначала обсуждение",
                    "Runde $r: zweite Abstimmung — erst Diskussion", "Ronda $r: segunda votación — primero el debate", "Round $r: seconda votazione — prima la discussione",
                    "Rodada $r: segunda votação — primeiro a discussão")
            }
            "tie" -> {
                val w = names(1)
                tr("Tie: $w. One minute to defend and a revote", "Нічия: $w. Хвилина на захист і переголосування", "Ничья: $w. Минута на защиту и переголосование",
                    "Gleichstand: $w. Eine Minute Verteidigung, dann Neuabstimmung", "Empate: $w. Un minuto de defensa y nueva votación",
                    "Parità: $w. Un minuto per difendersi e si rivota", "Empate: $w. Um minuto de defesa e nova votação")
            }
            "exile" -> {
                val w = who(1)
                val how = if (s(2) == "lot") tr("tie again — decided by lot", "знову нічия — вирішив жереб", "снова ничья — решил жребий",
                    "wieder Gleichstand — das Los entschied", "otro empate — lo decidió el sorteo", "di nuovo parità — ha deciso il sorteggio", "empate de novo — decidido no sorteio")
                else Logic.votesText(n(3))
                tr("$w is exiled ($how)", "$w стає вигнанцем ($how)", "$w становится изгнанником ($how)", "$w wird verbannt ($how)",
                    "$w queda desterrado ($how)", "$w viene esiliato ($how)", "$w é exilado ($how)")
            }
            "end" -> {
                val w = names(1)
                tr("Game over! In the shelter: $w", "Гра завершена! В укритті: $w", "Игра окончена! В убежище: $w", "Spiel vorbei! Im Bunker: $w",
                    "¡Fin de la partida! En el refugio: $w", "Partita finita! Nel rifugio: $w", "Fim de jogo! No abrigo: $w")
            }
            "sp" -> special(a, room)
            else -> e
        }
    }

    /** «🃏 Ім'я грає «Картка»: що сталося». a = [sp, хто, своя картка, дія, аргументи…]. */
    private fun special(a: List<String>, room: Room?): String {
        fun s(i: Int) = a.getOrElse(i) { "" }
        fun n(i: Int) = s(i).toIntOrNull() ?: 0
        fun name(id: String) = room?.player(id)?.name ?: "?"
        fun who(i: Int) = name(s(i))
        fun names(i: Int) = s(i).split(',').filter { it.isNotEmpty() }.joinToString { name(it) }
        fun card(i: Int) = Code.show(s(i))
        fun cards(i: Int) = s(i).split(',').filter { it.isNotEmpty() }.joinToString { Code.show(it) }
        val me = who(1)
        val own = Specials.card(s(2))?.title ?: s(2)
        val effId = s(3)
        val eff = Specials.card(effId)?.title ?: effId
        val t = 4
        val what: String = when (effId) {
            "sex_last" -> { val x = who(t); tr("gives their health to $x", "віддає своє здоров'я гравцю $x", "отдаёт своё здоровье игроку $x", "gibt seine Gesundheit an $x", "da su salud a $x", "dà la sua salute a $x", "dá sua saúde para $x") }
            "pills" -> { val x = who(t); tr("removes $x's health", "вилучає здоров'я в $x", "убирает здоровье у $x", "entfernt die Gesundheit von $x", "elimina la salud de $x", "elimina la salute di $x", "tira a saúde de $x") }
            "expired_pills" -> { val x = who(t); val f = card(t + 1)
                tr("removes $x's health, and they get the fact «$f»", "вилучає здоров'я в $x, а той отримує факт «$f»", "убирает здоровье у $x, а тот получает факт «$f»",
                    "entfernt die Gesundheit von $x, dafür bekommt $x den Fakt „$f“", "elimina la salud de $x, que recibe el hecho «$f»", "elimina la salute di $x, che riceve il fatto «$f»", "tira a saúde de $x, que recebe o fato «$f»") }
            "more_details" -> { val k = card(t); val x = who(t + 1); val g = card(t + 2)
                tr("takes the fact «$k», and $x gets «$g»", "бере факт «$k», а $x отримує «$g»", "берёт факт «$k», а $x получает «$g»",
                    "nimmt den Fakt „$k“, und $x bekommt „$g“", "se queda el hecho «$k» y $x recibe «$g»", "prende il fatto «$k» e $x riceve «$g»", "fica com o fato «$k» e $x recebe «$g»") }
            "other_prof" -> { val c = card(t); tr("gets another profession: $c", "отримує ще одну професію: $c", "получает ещё одну профессию: $c", "bekommt einen weiteren Beruf: $c", "recibe otra profesión: $c", "riceve un'altra professione: $c", "recebe mais uma profissão: $c") }
            "need_more" -> { val x = who(t); tr("takes baggage from $x", "забирає багаж у $x", "забирает багаж у $x", "nimmt $x Gepäck weg", "le quita equipaje a $x", "prende il bagaglio di $x", "pega a bagagem de $x") }
            "revenge" -> { val k = n(t); val v = names(t + 1)
                val cardsW = plural(k, "card" to "cards", Triple("картку", "картки", "карток"), Triple("карту", "карты", "карт"), "Karte" to "Karten", "carta" to "cartas", "carta" to "carte", "carta" to "cartas")
                tr("takes $k baggage $cardsW from those who voted against: $v", "забирає $k $cardsW багажу в тих, хто голосував проти: $v", "забирает $k $cardsW багажа у тех, кто голосовал против: $v",
                    "nimmt $k Gepäck-$cardsW von denen, die dagegen gestimmt haben: $v", "quita $k $cardsW de equipaje a quienes votaron en contra: $v",
                    "prende $k $cardsW bagaglio a chi ha votato contro: $v", "pega $k $cardsW de bagagem de quem votou contra: $v") }
            "swap_bio", "swap_fact", "swap_health", "swap_prof" -> { val cat = categoryName(effId.removePrefix("swap_").let { if (it == "prof") "prof" else it }); val x = who(t)
                tr("swaps «$cat» cards with $x", "обмінюється картками «$cat» з $x", "меняется картами «$cat» с $x", "tauscht „$cat“-Karten mit $x", "intercambia cartas de «$cat» con $x", "scambia le carte «$cat» con $x", "troca cartas de «$cat» com $x") }
            "swap_bag_all" -> { val x = who(t); tr("swaps all revealed baggage with $x", "обмінюється всім відкритим багажем з $x", "меняется всем открытым багажом с $x", "tauscht das ganze offene Gepäck mit $x", "intercambia todo el equipaje revelado con $x", "scambia tutto il bagaglio scoperto con $x", "troca toda a bagagem revelada com $x") }
            "honest_fact", "honest_bag", "honest_hobby", "honest_health", "honest_bio" -> { val cat = categoryName(effId.removePrefix("honest_")); val k = n(t)
                tr("reshuffles the revealed «$cat» cards ($k)", "перетасовує відкриті картки «$cat» ($k шт.)", "перетасовывает открытые карты «$cat» ($k шт.)", "mischt die offenen „$cat“-Karten neu ($k)", "baraja de nuevo las cartas de «$cat» reveladas ($k)", "rimescola le carte «$cat» scoperte ($k)", "reembaralha as cartas de «$cat» reveladas ($k)") }
            "elixir" -> { val x = who(t); tr("now has the same age as $x", "тепер має вік як у $x", "теперь того же возраста, что и $x", "ist jetzt so alt wie $x", "ahora tiene la misma edad que $x", "ora ha la stessa età di $x", "agora tem a mesma idade de $x") }
            "mistake" -> { val x = who(t + 2)
                if (s(t) == "age") { val ag = n(t + 1); tr("takes the age $ag (like $x)", "бере собі вік $ag (як у $x)", "берёт себе возраст $ag (как у $x)", "nimmt das Alter $ag an (wie $x)", "toma la edad de $ag (como $x)", "prende l'età di $ag anni (come $x)", "fica com a idade $ag (como $x)") }
                else tr("takes the same sex as $x", "бере собі стать як у $x", "берёт себе пол как у $x", "nimmt das Geschlecht von $x an", "toma el mismo sexo que $x", "prende lo stesso sesso di $x", "fica com o mesmo sexo de $x") }
            "fake_diploma" -> { val x = who(t); val c = card(t + 1); tr("replaces $x's profession with «$c»", "замінює професію $x на «$c»", "меняет профессию $x на «$c»", "ersetzt den Beruf von $x durch „$c“", "cambia la profesión de $x por «$c»", "sostituisce la professione di $x con «$c»", "troca a profissão de $x por «$c»") }
            "first_found" -> { val c = card(t); tr("claims the shelter card «$c»", "привласнює картку укриття «$c»", "присваивает карту убежища «$c»", "eignet sich die Bunkerkarte „$c“ an", "se queda la carta de refugio «$c»", "si appropria della carta rifugio «$c»", "fica com a carta de abrigo «$c»") }
            "explored" -> { val c = card(t); val f = cards(t + 1); tr("removes «$c» and reveals: $f", "вилучає «$c» і відкриває: $f", "убирает «$c» и открывает: $f", "entfernt „$c“ und deckt auf: $f", "elimina «$c» y revela: $f", "elimina «$c» e scopre: $f", "tira «$c» e revela: $f") }
            "precise" -> { val cat = categoryName(s(t)); tr("until the end of the round everyone reveals «$cat» if it's still hidden", "до кінця раунду всі відкривають «$cat», якщо вона ще закрита", "до конца раунда все открывают «$cat», если она ещё закрыта", "bis Rundenende decken alle „$cat“ auf, falls noch verdeckt", "hasta el final de la ronda todos revelan «$cat» si sigue oculta", "fino alla fine del round tutti scoprono «$cat» se è ancora coperta", "até o fim da rodada todos revelam «$cat» se ainda estiver oculta") }
            "silence" -> tr("everyone stays silent until the vote this round — only gestures and mime", "до голосування в цьому раунді всі мовчать — лише жести й пантоміма", "до голосования в этом раунде все молчат — только жесты и пантомима", "bis zur Abstimmung schweigen in dieser Runde alle — nur Gesten und Pantomime", "todos callan hasta la votación de esta ronda: solo gestos y mímica", "tutti in silenzio fino alla votazione di questo round: solo gesti e mimica", "todos ficam calados até a votação desta rodada — só gestos e mímica")
            "kompromat" -> { val x = who(t); tr("this round votes against $x are doubled, and their own vote doesn't count", "у цьому раунді голоси проти $x множаться на два, а власний голос не враховується", "в этом раунде голоса против $x умножаются на два, а собственный голос не учитывается", "in dieser Runde zählen Stimmen gegen $x doppelt, die eigene Stimme zählt nicht", "esta ronda los votos contra $x valen doble y su propio voto no cuenta", "in questo round i voti contro $x valgono doppio e il proprio voto non conta", "nesta rodada os votos contra $x valem o dobro e o próprio voto não conta") }
            "friends" -> { val x = who(t); tr("$x won't vote against them until the end of the round", "$x до кінця раунду не голосує проти нього", "$x до конца раунда не голосует против него", "$x stimmt bis Rundenende nicht gegen ihn", "$x no votará en su contra hasta el final de la ronda", "$x non vota contro di lui fino alla fine del round", "$x não vota contra ele até o fim da rodada") }
            "discrimination" -> { val x = who(t); tr("$x's vote doesn't count in this vote", "голос $x не враховується в цьому голосуванні", "голос $x не учитывается в этом голосовании", "die Stimme von $x zählt bei dieser Abstimmung nicht", "el voto de $x no cuenta en esta votación", "il voto di $x non conta in questa votazione", "o voto de $x não conta nesta votação") }
            "loud" -> tr("their vote counts as two in this vote", "його голос рахується як два в цьому голосуванні", "его голос считается за два в этом голосовании", "seine Stimme zählt bei dieser Abstimmung doppelt", "su voto cuenta doble en esta votación", "il suo voto conta doppio in questa votazione", "o voto dele vale por dois nesta votação")
            "black_mark" -> { val v = names(t); tr("$v get +1 vote against themselves in the next vote", "$v отримують +1 голос проти себе в наступному голосуванні", "$v получают +1 голос против себя в следующем голосовании", "$v bekommen bei der nächsten Abstimmung +1 Stimme gegen sich", "$v reciben +1 voto en contra en la próxima votación", "$v ricevono +1 voto contro nella prossima votazione", "$v recebem +1 voto contra na próxima votação") }
            "immaculate" -> { val x = who(t); tr("$x turns out to be pregnant — the task of continuing the human race is solved", "$x виявляється вагітним — завдання з продовженням роду вирішено", "$x оказывается беременным — задача продолжения рода решена", "$x ist schwanger — die Fortpflanzung ist gesichert", "$x resulta estar embarazado: la continuidad de la especie está resuelta", "$x risulta incinto: la continuazione della specie è assicurata", "$x está grávido — a continuidade da espécie está resolvida") }
            "therapy" -> { val x = who(t); tr("removes $x's phobia", "вилучає фобію в $x", "убирает фобию у $x", "entfernt die Phobie von $x", "elimina la fobia de $x", "elimina la fobia di $x", "tira a fobia de $x") }
            "spread_panic" -> { val c = card(t); val x = who(t + 1); tr("passes their phobia «$c» to $x", "передає свою фобію «$c» гравцю $x", "передаёт свою фобию «$c» игроку $x", "gibt seine Phobie „$c“ an $x weiter", "pasa su fobia «$c» a $x", "passa la sua fobia «$c» a $x", "passa sua fobia «$c» para $x") }
            "hidden_stash" -> { val c = cards(t); tr("finds a stash: $c", "знаходить схованку: $c", "находит тайник: $c", "findet ein Versteck: $c", "encuentra un escondite: $c", "trova un nascondiglio: $c", "encontra um esconderijo: $c") }
            "second_hobby" -> { val c = card(t); tr("gets another hobby: $c", "отримує ще одне хобі: $c", "получает ещё одно хобби: $c", "bekommt ein weiteres Hobby: $c", "recibe otra afición: $c", "riceve un altro hobby: $c", "recebe mais um hobby: $c") }
            "medical_check", "interrogation" -> { val cat = categoryName(if (effId == "medical_check") "health" else "fact"); val x = who(t)
                tr("makes $x reveal «$cat»", "змушує $x відкрити «$cat»", "заставляет $x открыть «$cat»", "zwingt $x, „$cat“ aufzudecken", "obliga a $x a revelar «$cat»", "costringe $x a scoprire «$cat»", "obriga $x a revelar «$cat»") }
            "confession" -> tr("everyone reveals their facts", "усі відкривають свої факти", "все открывают свои факты", "alle decken ihre Fakten auf", "todos revelan sus hechos", "tutti scoprono i loro fatti", "todos revelam seus fatos")
            "amnesia" -> { val x = who(t); tr("removes $x's fact", "вилучає факт у $x", "убирает факт у $x", "entfernt einen Fakt von $x", "elimina un hecho de $x", "elimina un fatto di $x", "tira um fato de $x") }
            "immunity" -> tr("votes against them don't count in this vote", "голоси проти нього в цьому голосуванні не враховуються", "голоса против него в этом голосовании не учитываются", "Stimmen gegen ihn zählen bei dieser Abstimmung nicht", "los votos en su contra no cuentan en esta votación", "i voti contro di lui non contano in questa votazione", "os votos contra ele não contam nesta votação")
            "slander" -> { val x = who(t); tr("$x gets +1 vote against themselves in the next vote", "$x отримує +1 голос проти себе в наступному голосуванні", "$x получает +1 голос против себя в следующем голосовании", "$x bekommt bei der nächsten Abstimmung +1 Stimme gegen sich", "$x recibe +1 voto en contra en la próxima votación", "$x riceve +1 voto contro nella prossima votazione", "$x recebe +1 voto contra na próxima votação") }
            "redirect" -> { val x = who(t); tr("in this vote all votes against them go to $x", "у цьому голосуванні всі голоси проти нього переходять на $x", "в этом голосовании все голоса против него переходят на $x", "bei dieser Abstimmung gehen alle Stimmen gegen ihn an $x", "en esta votación todos los votos en su contra pasan a $x", "in questa votazione tutti i voti contro di lui passano a $x", "nesta votação todos os votos contra ele passam para $x") }
            "rejuvenation" -> { val ag = n(t); val y = Code.bioText(Bio(true, ag), I18n.lang).substringAfter(", ")
                tr("gets younger: now $y", "молодшає: тепер йому $y", "молодеет: теперь ему $y", "wird jünger: jetzt $y", "rejuvenece: ahora tiene $y", "ringiovanisce: ora ha $y", "rejuvenesce: agora tem $y") }
            "old_age" -> { val x = who(t); val ag = n(t + 1); val y = Code.bioText(Bio(true, ag), I18n.lang).substringAfter(", ")
                tr("$x ages: now $y", "$x старішає: тепер $y", "$x стареет: теперь $y", "$x altert: jetzt $y", "$x envejece: ahora tiene $y", "$x invecchia: ora ha $y", "$x envelhece: agora tem $y") }
            "fertility" -> { val x = who(t); tr("$x is no longer infertile", "$x більше не безплідний", "$x больше не бесплоден", "$x ist nicht mehr unfruchtbar", "$x ya no es estéril", "$x non è più sterile", "$x não é mais estéril") }
            "heal" -> tr("recovers: now perfectly healthy", "одужує: тепер ідеально здоровий", "выздоравливает: теперь идеально здоров", "wird gesund: jetzt kerngesund", "se cura: ahora está perfectamente sano", "guarisce: ora è in perfetta salute", "se cura: agora está perfeitamente saudável")
            "contagion" -> { val x = who(t); val c = card(t + 1); tr("infects $x: «$c»", "заражає $x: «$c»", "заражает $x: «$c»", "steckt $x an: „$c“", "contagia a $x: «$c»", "contagia $x: «$c»", "contagia $x: «$c»") }
            "scouting" -> { val c = card(t); tr("reveals a shelter card: $c", "відкриває картку укриття: $c", "открывает карту убежища: $c", "deckt eine Bunkerkarte auf: $c", "revela una carta de refugio: $c", "scopre una carta rifugio: $c", "revela uma carta de abrigo: $c") }
            "sabotage" -> { val c = card(t); tr("removes the shelter card «$c»", "вилучає картку укриття «$c»", "убирает карту убежища «$c»", "entfernt die Bunkerkarte „$c“", "elimina la carta de refugio «$c»", "elimina la carta rifugio «$c»", "tira a carta de abrigo «$c»") }
            "plan_b" -> tr("everyone votes again, choosing other candidates", "усі голосують знову, обираючи інших кандидатів", "все голосуют заново, выбирая других кандидатов", "alle stimmen neu ab und wählen andere Kandidaten", "todos vuelven a votar eligiendo a otros candidatos", "tutti rivotano scegliendo altri candidati", "todos votam de novo escolhendo outros candidatos")
            else -> ""
        }
        val via = if (s(2) == "same_again" && effId != "same_again") tr(" (repeats «$eff»)", " (повторює «$eff»)", " (повторяет «$eff»)", " (wiederholt „$eff“)", " (repite «$eff»)", " (ripete «$eff»)", " (repete «$eff»)") else ""
        return tr("🃏 $me plays «$own»$via: $what", "🃏 $me грає «$own»$via: $what", "🃏 $me играет «$own»$via: $what", "🃏 $me spielt „$own“$via: $what",
            "🃏 $me juega «$own»$via: $what", "🃏 $me gioca «$own»$via: $what", "🃏 $me joga «$own»$via: $what")
    }
}
