package ua.bunker.game.web

import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.Element
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.HTMLTemplateElement
import org.w3c.dom.Node
import ua.bunker.game.CATEGORIES
import ua.bunker.game.Game
import ua.bunker.game.Logic
import ua.bunker.game.Look
import ua.bunker.game.Need
import ua.bunker.game.Player
import ua.bunker.game.Room
import ua.bunker.game.SpecialArgs
import ua.bunker.game.Specials
import ua.bunker.game.Texts
import ua.bunker.game.baseKey
import ua.bunker.game.bunkerText
import ua.bunker.game.Style
import ua.bunker.game.categoryLabel
import ua.bunker.game.specialBanners

fun esc(s: String): String = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    .replace("\"", "&quot;").replace("'", "&#39;")
private fun multi(s: String) = esc(s).replace("\n", "<br>")
private fun avatar(p: Player, size: Int, all: Boolean = false) =
    AvatarSvg.svg(p.look, p.cards, if (all) p.cards.keys else p.revealed, size, all || p.alive)

/** Малює весь інтерфейс у #app і обробляє натискання. */
object View {
    private var last = ""
    private var wakeLock: dynamic = null

    fun render() {
        val app = document.getElementById("app") ?: return
        val html = screen() + dialog() + banner() + errorBox()
        if (html == last) return
        last = html
        // Оновлюємо лише змінене: кнопки під пальцем не зникають, фокус у полях лишається
        val tpl = document.createElement("template") as HTMLTemplateElement
        tpl.innerHTML = html
        morphChildren(app, tpl.content)
        tickTimer()
        keepAwake()
    }

    /** Мінімально змінює [old], щоб він став як [new] (простий аналог morphdom). */
    private fun morphChildren(old: Node, new: Node) {
        val o = old.childNodes; val n = new.childNodes
        var i = 0
        while (i < n.length) {
            val nn = n.item(i)!!
            val oo = o.item(i)
            when {
                oo == null -> old.appendChild(nn.cloneNode(true))
                oo.nodeType != nn.nodeType || oo.nodeName != nn.nodeName -> old.replaceChild(nn.cloneNode(true), oo)
                nn.nodeType == Node.TEXT_NODE -> if (oo.nodeValue != nn.nodeValue) oo.nodeValue = nn.nodeValue
                nn is Element && oo is Element -> {
                    if (oo.tagName == "svg") { if (oo.outerHTML != nn.outerHTML) old.replaceChild(nn.cloneNode(true), oo) }
                    else {
                        val na = nn.attributes; val oa = oo.attributes
                        for (j in oa.length - 1 downTo 0) { val a = oa.item(j)!!; if (!nn.hasAttribute(a.name)) oo.removeAttribute(a.name) }
                        for (j in 0 until na.length) { val a = na.item(j)!!; if (oo.getAttribute(a.name) != a.value) oo.setAttribute(a.name, a.value) }
                        if (oo is HTMLInputElement && oo.value != (nn as HTMLInputElement).getAttribute("value").orEmpty() && document.activeElement != oo)
                            oo.value = nn.getAttribute("value").orEmpty()
                        morphChildren(oo, nn)
                    }
                }
                else -> if (oo.nodeValue != nn.nodeValue) oo.nodeValue = nn.nodeValue
            }
            i++
        }
        while (o.length > n.length) old.removeChild(o.item(o.length - 1)!!)
    }

    /** Розкривний розділ, що пам'ятає, чи його відкрили. */
    private val openState = mutableMapOf<String, Boolean>()
    private fun details(id: String, defaultOpen: Boolean, summary: String, body: String) =
        "<details class='card' id='$id'${if (openState[id] ?: defaultOpen) " open" else ""}><summary>$summary</summary>$body</details>"

    private fun screen(): String {
        val r = App.room
        return when {
            App.code == null -> home()
            r == null -> "<div class='narrow center-screen'><div class='spinner'></div><p>${if (App.offline) "Немає з'єднання, пробую ще…" else "Завантаження кімнати…"}</p>" +
                "<button class='text' data-a='leave'>Скасувати</button></div>"
            r.status == "lobby" -> lobby(r)
            r.status == "end" -> end(r)
            else -> game(r)
        }
    }

    // ---------------- Головна ----------------
    private fun home(): String = buildString {
        append("<div class='narrow'>")
        append("<div class='logo-plate'><img class='logo-img' src='logo.png' alt='Укриття №17'></div><div class='hazard'></div><p class='sub'>Переконай інших, що саме ти потрібен в укритті</p>")
        append("<label class='field'><span>Твоє ім'я</span><input id='name' maxlength='20' autocomplete='nickname' value='${esc(App.name)}'></label>")
        append("<div class='row look-row' data-a='look'>${AvatarSvg.svg(App.look, emptyMap(), emptySet(), 64)}" +
            "<div class='grow'><b>Твій персонаж</b><div class='hint'>Відкриті картки домальовують його під час гри</div></div><button class='text'>Змінити</button></div>")
        append("<button class='primary big' data-a='create-open'${dis()}>＋ Створити кімнату</button>")
        append("<hr>")
        append("<label class='field'><span>Код кімнати</span><input id='code' inputmode='numeric' pattern='[0-9]*' maxlength='6' value='${esc(App.joinCode)}'></label>")
        append("<button class='outline big' data-a='join'${dis()}>Увійти</button>")
        if (!App.serverBaked || App.showServer) {
            append("<label class='field'><span>Адреса сервера (Firebase)</span><input id='server' value='${esc(App.server)}' placeholder='https://….firebaseio.com'></label>")
        }
        append(rules())
        if (!isStandalone() && isIos()) append("<div class='card tip'>📲 Щоб грати як у застосунку: натисни «Поділитися» ⬆️ → «На екран «Додому»».</div>")
        append("<p class='version'>Веб-версія ${WebBuild.VERSION_NAME}</p>")
        append("</div>")
    }

    private fun rules() = "<div class='card clickable' data-a='rules'><b>Як грати ${if (App.rulesOpen) "▲" else "▼"}</b>" +
        (if (App.rulesOpen) "<p class='small'>${multi(Texts.RULES)}</p>" else "") + "</div>"

    // ---------------- Лобі ----------------
    private fun lobby(r: Room): String = buildString {
        val isHost = r.host == App.myId
        append("<div class='narrow center'>")
        if (r.name.isNotBlank()) {
            append("<p class='hint caps'>Кімната</p><h2 class='room-name'>${esc(r.name)}</h2><div class='code'>${r.code}</div>")
        } else append("<p class='hint caps'>Код кімнати</p><div class='code big'>${r.code}</div>")
        append("<button class='outline' data-a='invite'>📤 Запросити друзів</button>")
        append("<p class='hint'>Фобії: ${if (r.phobias) "так" else "ні"} · Особливі умови: ${if (r.specials) "так" else "ні"}</p>")
        append("<h3 class='sec'>Гравці: ${r.players.size}</h3><div class='list'>")
        r.players.forEach { p ->
            val mine = p.id == App.myId
            append("<div class='card row${if (mine) " clickable" else ""}'${if (mine) " data-a='look'" else ""}>")
            append(AvatarSvg.svg(if (mine) App.look else p.look, emptyMap(), emptySet(), 48))
            append("<div class='grow'>${esc(p.name)}${if (mine) " (ти)" else ""}</div>")
            if (mine) append("<span class='hint'>змінити вигляд</span>")
            if (p.id == r.host) append("<span class='star'>★</span>")
            append("</div>")
        }
        append("</div>")
        if (isHost) {
            append("<button class='primary big' data-a='start'${if (App.busy || r.players.size < Logic.MIN_PLAYERS) " disabled" else ""}>Почати гру</button>")
            append("<p class='hint'>${if (Logic.twoCharacters(r.players.size)) "Вас ${r.players.size} — кожен гратиме двома персонажами" else "4–16 гравців. Удвох чи втрьох кожен грає двома персонажами"}</p>")
        } else append("<p class='hint'>Чекаємо, поки творець кімнати почне гру…</p>")
        append("<div class='row center-row'><button class='text' data-a='leave'>Вийти з кімнати</button>")
        if (isHost) append("<button class='text bad' data-a='close-room'>Закрити кімнату</button>")
        append("</div><p class='version'>Веб-версія ${WebBuild.VERSION_NAME}</p></div>")
    }

    // ---------------- Гра ----------------
    private fun game(r: Room): String {
        val g = r.game ?: return ""
        val myChars = r.charsOf(App.myId)
        val owners = r.players.associate { it.id to it.name + if (it.alive) "" else ", забрав у вигнання" }
        return buildString {
            append("<div class='game'>")
            append("<header class='g-head row'><div class='grow'><h2 class='round'>Раунд ${g.round} / ${Logic.ROUNDS}</h2>")
            append("<div class='hint'>Місць: ${g.seats} · У грі: ${r.alive.size} з ${g.total} · Ціль: ${Logic.goalTitle(g.goal)}</div>")
            append("<div class='hint small'>${esc(r.name.ifBlank { "Кімната" })} · ${r.code}</div></div>")
            if (App.offline) append("<span class='bad'>⚠︎</span>")
            append("<button class='icon' data-a='sound' title='Звук'>${if (App.soundOn) "🔊" else "🔇"}</button>")
            append("<button class='icon' data-a='exit' title='Вийти з гри'>🚪</button></header>")

            append("<section class='g-phase'>${phase(r, g)}</section>")
            append("<section class='g-info'>")
            append(catastrophe(g))
            append(bunkerBoard(g, owners, all = false))
            append("</section>")

            append("<section class='g-me'>")
            myChars.forEach { c ->
                append("<div class='row me-head'>${avatar(c, 64)}<div><h3 class='sec'>${if (myChars.size > 1) "Персонаж «${esc(c.name)}»" else "Мої картки"}${if (!c.alive) " (вигнанець)" else ""}</h3>")
                append("<div class='hint'>Так його бачать інші</div></div></div>")
                append(myCards(c, g))
            }
            append("</section>")

            append("<section class='g-players'><h3 class='sec'>Гравці</h3><div class='players'>")
            r.players.forEach { append(playerCard(it, r, g, myChars)) }
            append("</div></section>")

            append("<section class='g-log'>")
            append(details("d-log", false, "📜 Хід гри", "<p class='small'>" + g.log.asReversed().joinToString("<br>") { esc(it) } + "</p>"))
            append("</section>")
            append("</div>")
        }
    }

    private fun phase(r: Room, g: Game): String = buildString {
        val (title, hint, waiting) = Texts.phase(r, g)
        val me = r.player(App.myId)
        val myChars = r.charsOf(App.myId)
        append("<div class='card phase'><div class='hazard'></div><div class='phase-in'><h2 class='orange caps'>${esc(title)}</h2><p>${esc(hint)}</p>")
        specialBanners(r, g).forEach { append("<p class='purple'>${esc(it)}</p>") }
        append(timer(g))
        if (g.phase == "result" && g.tally.isNotEmpty()) {
            g.tally.entries.sortedByDescending { it.value }.forEach { (id, n) -> append("<div class='small'>${esc(r.player(id)?.name ?: "?")}: $n ${Logic.votesWord(n)}</div>") }
        }
        if (g.phase == "vote") myChars.mapNotNull { g.votes[it.id] }.distinct().forEach {
            append("<p class='orange'>Твій голос: проти ${esc(r.player(it)?.name ?: "?")}</p>")
        }
        if (waiting.isNotEmpty()) append("<p class='hint small'>Чекаємо: ${esc(waiting.joinToString { it.name })}</p>")
        if ((g.phase == "discuss" || g.phase == "result") && me != null) {
            val done = me.id in g.ready
            append("<button class='primary wide' data-a='ready'${if (done || App.busy) " disabled" else ""}>${if (done) "Ти готовий ✓" else if (g.phase == "result") "Далі" else "Готовий"}</button>")
        }
        if (r.host == App.myId && waiting.isNotEmpty()) append("<button class='text' data-a='skip'>Не чекати (ведучий)</button>")
        append("</div></div>")
    }

    private fun timer(g: Game): String {
        val end = g.timerAt + g.timerSecs * 1000L
        if (g.timerSecs > 0 && App.now() < end) {
            return "<div class='timer row' data-end='$end' data-secs='${g.timerSecs}'><span class='grow'>⏱ ${esc(g.timerLabel)}</span>" +
                "<b class='timer-left'></b><button class='text' data-a='timer-stop'>Стоп</button></div><div class='bar'><div class='bar-fill'></div></div>"
        }
        val (secs, label) = when {
            g.phase == "reveal" -> 30 to "Виступ"
            g.phase == "vote" && g.revote -> 60 to "Захист"
            g.phase == "discuss" -> 60 to "Обговорення"
            else -> return ""
        }
        return "<button class='outline' data-a='timer:$secs:$label'>⏱ $label ${if (secs < 60) "$secs с" else "${secs / 60} хв"}</button>"
    }

    /** Оновлює відлік таймера без перемальовування всього екрана. */
    fun tickTimer() {
        val el = document.querySelector(".timer") as? HTMLElement ?: return
        val end = el.getAttribute("data-end")!!.toLong(); val secs = el.getAttribute("data-secs")!!.toInt()
        val left = ((end - App.now()) / 1000).coerceAtLeast(0)
        val t = document.querySelector(".timer-left") as? HTMLElement
        t?.textContent = "${left / 60}:${(left % 60).toString().padStart(2, '0')}"
        t?.className = "timer-left" + if (left <= 5) " bad" else ""
        (document.querySelector(".bar-fill") as? HTMLElement)?.style?.width = "${((end - App.now()).coerceAtLeast(0) * 100.0 / (secs * 1000)).coerceIn(0.0, 100.0)}%"
        if (left <= 0) { last = ""; render() }
    }

    /** Ігрова картка як у коробці: рамка категорії, жовта шапка, чорне поле з іконкою, жовта плашка зі значенням. */
    private fun gameCard(cat: String, value: String, title: String = Style.header(cat), tag: String? = null, tagIcon: String? = null, dim: Boolean = false, note: String? = null) =
        "<div class='gcard${if (dim) " dim" else ""}' style='--frame:${css(Style.frame(cat))}'><div class='gc-in'>" +
            "<div class='gc-head${if (title.length > 10) " long" else ""}'>${esc(title)}</div>" +
            "<div class='gc-mid'><div class='gc-ic'>${icon(cat)}</div>" +
            (if (tag != null) "<div class='gc-tag'>${if (tagIcon != null) icon(tagIcon, "ic-s") else ""} ${esc(tag)}</div>" else "") +
            (if (note != null) "<div class='gc-note${if (dim) " red" else ""}'>${esc(note)}</div>" else "") +
            "</div><div class='gc-val' style='--vs:${(Style.valueScale(value) * 100)}'>${esc(value)}</div></div></div>"

    private fun cardBack(caption: String?) =
        "<div class='gback'><img src='card_back.png' alt=''>${if (caption != null) "<span>${esc(caption)}</span>" else ""}</div>"

    /** Широка картка: катастрофа й особливі умови. */
    private fun wideCard(cat: String, header: String, title: String, body: String) =
        "<div class='wcard ${cat}' style='--frame:${css(Style.frame(cat))}'><div class='wc-in'><div class='wc-head'>${icon(cat, "ic-h")}<span>${esc(header)}</span></div>" +
            "<div class='wc-body'><div class='wc-title'>${esc(title)}</div>$body</div></div></div>"

    private fun catastrophe(g: Game): String {
        val open = openState["d-cat"] ?: (g.round == 1)
        return "<div class='clickable' data-a='toggle:d-cat'>" + wideCard("catastrophe", "Катастрофа", g.catastrophe,
            if (open) "<p>${esc(g.catastropheText)}</p>" else "<p class='hint small'>Натисни, щоб прочитати</p>") + "</div>"
    }

    private fun bunkerBoard(g: Game, owners: Map<String, String>, all: Boolean) = buildString {
        append("<div class='card bunker'><h3 class='orange caps'>${icon("bunker", "ic-h")} Укриття</h3>")
        g.bunker.forEach { append("<div class='small'>• ${esc(it)}</div>") }
        if (g.bunkerCards.isNotEmpty()) {
            val open = if (all) g.bunkerCards.size else g.round.coerceAtMost(g.bunkerCards.size)
            append("<div class='cards mini'>")
            g.bunkerCards.forEachIndexed { i, c ->
                if (i >= open) append(cardBack("${i + 1}-й раунд")) else append(bunkerCard("c$i", c, g, owners))
            }
            g.bunkerExtra.entries.sortedBy { it.key }.forEach { (k, c) -> append(bunkerCard(k, c, g, owners)) }
            append("</div>")
        }
        append("</div>")
    }

    private fun bunkerCard(key: String, c: String, g: Game, owners: Map<String, String>): String {
        val removed = key in g.bunkerRemoved
        val note = when {
            removed -> "вилучено"
            g.bunkerOwner[key] != null -> owners[g.bunkerOwner[key]] ?: "?"
            else -> null
        }
        return gameCard("bunker", c, title = "Укриття", dim = removed, note = note)
    }

    /** Відкрита картка гравця в компактному вигляді. */
    private fun chip(cat: String, label: String, value: String, dim: Boolean = false) =
        "<div class='chip${if (dim) " dim" else ""}' style='--frame:${css(Style.frame(cat))}'><b>${esc(label)}</b><span>${esc(value)}</span></div>"

    private fun css(c: Long) = "#" + (c and 0xFFFFFF).toString(16).padStart(6, '0')

    private fun myCards(me: Player, g: Game): String = buildString {
        val allowed = if (g.phase == "reveal" && me.alive) Logic.allowedToReveal(me, g) else emptyList()
        append("<div class='cards'>")
        me.shownCards().forEach { (key, _, value) ->
            val open = key in me.revealed
            append("<div class='cardcell'>")
            append(gameCard(baseKey(key), value, tag = if (open) "відкрито" else "тільки ти", tagIcon = if (open) "eye" else "lock"))
            if (key in allowed) append("<button class='primary' data-a='reveal:${me.id}:$key'>Відкрити</button>")
            append("</div>")
        }
        append("</div>")
        Specials.card(me.special)?.let { sc ->
            val body = "<p>${esc(sc.text)}</p>" + if (!me.specialUsed)
                "<button class='primary' data-a='special:${me.id}'>Зіграти</button><div class='hint small'>Можна будь-коли, навіть після вигнання</div>" else ""
            append(wideCard("special", "Особливі умови · " + if (me.specialUsed) "зіграно" else "тільки ти", sc.title, body))
        }
    }

    private fun playerCard(p: Player, r: Room, g: Game, myChars: List<Player>): String = buildString {
        val status = when {
            g.phase == "vote" && p.id in g.votes -> "✓ проголосував"
            !p.alive -> "вигнанець"
            g.phase == "reveal" && Logic.mustReveal(p, g) -> "відкриває…"
            g.phase == "reveal" -> "✓ відкрив"
            (g.phase == "discuss" || g.phase == "result") && p.id in g.ready -> "✓ готовий"
            else -> ""
        }
        val canVote = g.phase == "vote" && p.id in g.candidates && p.alive && myChars.any { it.id != p.id }
        append("<div class='card row player${if (!p.alive) " out" else ""}${if (p.owner == App.myId) " mine" else ""}'>${avatar(p, 84)}<div class='grow'>")
        append("<div class='row'><b class='pname grow${if (!p.alive) " bad" else ""}'>${esc(p.name)}${if (p.owner == App.myId) " (ти)" else ""}</b><span class='hint small'>$status</span></div>")
        val shown = p.shownCards().filter { it.first in p.revealed }
        if (shown.isEmpty()) append("<div class='hint small'>Ще нічого не відкрив</div>")
        shown.forEach { (key, label, value) -> append(chip(baseKey(key), label, value)) }
        if (p.specialUsed) Specials.card(p.special)?.let { append("<div class='small purple'>🃏 Зіграв «${esc(it.title)}»</div>") }
        if (canVote) {
            val mine = g.votes.any { (v, t) -> t == p.id && r.player(v)?.owner == App.myId }
            append("<button class='outline bad-border' data-a='vote:${p.id}'>${if (mine) "Твій голос ✓" else "Проти"}</button>")
        }
        append("</div></div>")
    }

    // ---------------- Кінець ----------------
    private fun end(r: Room): String = buildString {
        val g = r.game
        val isHost = r.host == App.myId
        append("<div class='narrow'><h1 class='orange caps'>Гра завершена</h1>")
        if (g != null) {
            append("<p class='hint'>${esc(g.catastrophe)} · ${g.seats} ${Logic.placesWord(g.seats)}</p>")
            val (win, text) = Texts.goal(g, r.alive)
            append("<div class='card ${if (win) "win" else "lose"}'><div class='hazard'></div><div class='phase-in'><b class='caps'>Ціль: ${Logic.goalTitle(g.goal)}</b><p>${multi(text)}</p></div></div>")
        }
        append("<h3 class='sec good'>Потрапили в укриття</h3>")
        r.alive.forEach { append(fullPlayer(it)) }
        append("<p class='hint small'>Ті, хто в укритті, по черзі коментують свої картки, які відкрились у фіналі.</p>")
        val out = r.players.filter { !it.alive }
        if (out.isNotEmpty()) { append("<h3 class='sec bad'>Залишились на поверхні</h3>"); out.forEach { append(fullPlayer(it)) } }
        if (g != null) append(bunkerBoard(g, r.players.associate { it.id to it.name }, all = true))
        if (isHost) append("<button class='primary big' data-a='newgame'>Нова гра в цій кімнаті</button>")
        append("<button class='outline big' data-a='leave'>Вийти</button>")
        if (isHost) append("<button class='text bad' data-a='close-room'>Закрити кімнату</button>")
        append("</div>")
    }

    private fun fullPlayer(p: Player) = buildString {
        append("<div class='card row'>${avatar(p, 84, all = true)}<div class='grow'><b class='pname'>${esc(p.name)}${if (p.owner == App.myId) " (ти)" else ""}</b>")
        p.shownCards().forEach { (k, label, v) -> append(chip(baseKey(k), label, v, dim = k !in p.revealed)) }
        Specials.card(p.special)?.let { append("<div class='small purple'>Особливі умови: ${esc(it.title)}${if (p.specialUsed) " (зіграно)" else " (не зіграно)"}</div>") }
        append("</div></div>")
    }

    // ---------------- Вікна ----------------
    private fun modal(title: String, body: String, buttons: String) =
        "<div class='overlay' data-a='close-bg'><div class='modal'><h3>$title</h3><div class='modal-body'>$body</div><div class='modal-buttons'>$buttons</div></div></div>"

    private fun pick(label: String, selected: Boolean, action: String) =
        "<div class='pick${if (selected) " on" else ""}' data-a='$action'><span class='radio'></span>${esc(label)}</div>"

    private fun dialog(): String {
        val r = App.room
        return when (val d = App.dialog) {
            null -> ""
            is Dialog.EditLook -> {
                fun sw(kind: String, colors: List<Long>, sel: Int) = "<div class='label'>${mapOf("skin" to "Шкіра", "hair" to "Волосся", "shirt" to "Одяг")[kind]}</div><div class='swatches'>" +
                    colors.mapIndexed { i, c -> "<span class='sw${if (i == sel) " on" else ""}' style='background:#${(c and 0xFFFFFF).toString(16).padStart(6, '0')}' data-a='$kind:$i'></span>" }.joinToString("") + "</div>"
                modal("Твій персонаж",
                    "<div class='center'>${AvatarSvg.svg(d.look, emptyMap(), emptySet(), 120)}</div>" +
                        sw("skin", Look.SKIN_ARGB, d.look.skin) + sw("hair", Look.HAIR_ARGB, d.look.hair) + sw("shirt", Look.SHIRT_ARGB, d.look.shirt) +
                        "<div class='label'>Обличчя</div><div class='swatches'>" +
                        Look.FACES.indices.joinToString("") { i -> "<span class='face${if (i == d.look.face) " on" else ""}' data-a='face:$i'>${AvatarSvg.svg(d.look.copy(face = i), emptyMap(), emptySet(), 44)}</span>" } +
                        "</div><button class='text' data-a='look-random'>🎲 Випадково</button>",
                    "<button class='text' data-a='close'>Скасувати</button><button class='text orange' data-a='look-ok'>Готово</button>")
            }
            is Dialog.Create -> modal("Нова кімната",
                toggle("Фобії", "Сьома картка персонажа. В інструкції її немає", d.phobias, "opt-phobia") +
                    toggle("Особливі умови", "Кожен отримує таємну картку з особливим ефектом", d.specials, "opt-special"),
                "<button class='text' data-a='close'>Скасувати</button><button class='primary' data-a='create-ok'>Створити</button>")
            is Dialog.Reveal -> {
                val c = r?.player(d.charId) ?: return ""
                val two = (r.charsOf(App.myId).size > 1)
                modal("Відкрити «${esc(categoryLabel(baseKey(d.key)))}»?", "<p>${esc((if (two) "${c.name}: " else "") + (c.cards[d.key] ?: ""))}</p>",
                    "<button class='text' data-a='close'>Скасувати</button><button class='primary' data-a='reveal-ok'>Відкрити</button>")
            }
            is Dialog.Vote -> {
                val p = r?.player(d.targetId) ?: return ""
                val two = (r.charsOf(App.myId).size > 1)
                modal("Голосувати проти ${esc(p.name)}?",
                    "<p>${esc((if (two) "Проголосують обидва твої персонажі (крім самого ${p.name}). " else "") + "Голос можна змінити, поки не проголосували всі.")}</p>",
                    "<button class='text' data-a='close'>Скасувати</button><button class='primary' data-a='vote-ok'>Голосувати</button>")
            }
            is Dialog.Special -> special(d, r ?: return "")
            Dialog.Exit -> {
                val isHost = r?.host == App.myId
                modal("Вийти з гри?", "<p>${if (isHost) "Ти творець кімнати — без тебе гра зупиниться. Повернутися можна за тим самим кодом." else "Повернутися можна за тим самим кодом кімнати."}</p>",
                    "<button class='text' data-a='close'>Залишитися</button>" + (if (isHost) "<button class='text bad' data-a='close-room'>Закрити кімнату</button>" else "") +
                        "<button class='text' data-a='leave'>Вийти</button>")
            }
            Dialog.CloseRoom -> modal("Закрити кімнату?", "<p>Кімнату буде видалено для всіх гравців. Це не можна скасувати.</p>",
                "<button class='text' data-a='close'>Скасувати</button><button class='text bad' data-a='close-room-ok'>Закрити</button>")
        }
    }

    private fun toggle(title: String, hint: String, on: Boolean, action: String) =
        "<div class='row toggle-row clickable' data-a='$action'><div class='grow'><b>$title</b><div class='hint small'>$hint</div></div><span class='switch${if (on) " on" else ""}'></span></div>"

    private fun special(d: Dialog.Special, r: Room): String {
        val g = r.game ?: return ""
        val me = r.player(d.charId) ?: return ""
        val own = Specials.card(me.special) ?: return ""
        val c = Specials.effective(own.id, g)
        val body = StringBuilder("<p>${esc(own.text)}</p>")
        var ready = false
        if (c == null) body.append("<p class='bad'>Ще ніхто не зіграв картку — нема що повторювати.</p>")
        else {
            if (own.id == "same_again") body.append("<p class='purple small'>Повториться: «${esc(c.title)}» — ${esc(c.text)}</p>")
            when (c.need) {
                Need.TARGET, Need.TARGET_KEEP, Need.TARGET_PART -> {
                    val ts = Specials.targets(c.id, me, r)
                    if (c.need == Need.TARGET_KEEP) {
                        body.append("<b>Яку картку фактів залишити собі?</b>")
                        d.drawn.forEachIndexed { i, f -> body.append(pick(f, d.keep == i, "sp-keep:$i")) }
                        body.append("<b>Кому віддати іншу?</b>")
                    } else body.append("<b>Обери гравця:</b>")
                    if (ts.isEmpty()) body.append("<p class='hint'>Зараз немає кого обрати.</p>")
                    ts.forEach { t ->
                        val cat = when (c.id) {
                            "elixir", "mistake", "swap_bio" -> "bio"; "pills", "expired_pills", "swap_health" -> "health"
                            "fake_diploma" -> "prof"; "need_more", "swap_bag_all" -> "bag"; "swap_fact" -> "fact"; else -> null
                        }
                        val extra = cat?.let { k -> t.openKeys(k).joinToString { t.cards[it]!! }.ifEmpty { null }?.let { " — $it" } } ?: ""
                        body.append(pick(t.name + (if (!t.alive) " (вигнанець)" else "") + extra, d.target == t.id, "sp-target:${t.id}"))
                    }
                    if (c.need == Need.TARGET_PART) {
                        body.append("<b>Що взяти?</b>").append(pick("Вік", d.part == "age", "sp-part:age")).append(pick("Стать", d.part == "gender", "sp-part:gender"))
                    }
                    ready = d.target != null
                }
                Need.CATEGORY -> {
                    body.append("<b>Який тип карток відкривають усі?</b>")
                    CATEGORIES.filter { (k, _) -> r.players.any { k in it.cards } }.forEach { (k, l) -> body.append(pick(l, d.cat == k, "sp-cat:$k")) }
                    ready = d.cat != null
                }
                Need.BUNKER -> {
                    body.append("<b>Обери відкриту картку укриття:</b>")
                    val list = Specials.openBunker(g).filter { c.id != "first_found" || it.first !in g.bunkerOwner }
                    if (list.isEmpty()) body.append("<p class='hint'>Немає відкритих карток укриття.</p>")
                    list.forEach { (k, t) -> body.append(pick(t, d.bunker == k, "sp-bunker:$k")) }
                    ready = d.bunker != null
                }
                Need.NONE -> { body.append("<b>Зіграти зараз?</b>"); ready = true }
            }
        }
        return modal("🃏 ${esc(own.title)}", body.toString(),
            "<button class='text' data-a='close'>Скасувати</button><button class='primary' data-a='sp-ok'${if (ready && !App.busy) "" else " disabled"}>Зіграти</button>")
    }

    private fun banner(): String {
        val p = App.exiled ?: return ""
        return "<div class='exile' data-a='banner'><div class='center'><div class='exile-icon'>☢</div>${avatar(p, 160, all = true)}" +
            "<h2>${esc(p.name)}</h2><div class='exile-title'>ВИГНАНЕЦЬ</div><p class='hint'>залишається на поверхні</p></div></div>"
    }

    private fun errorBox(): String = App.error?.let {
        "<div class='overlay' data-a='err'><div class='modal'><p>${multi(it)}</p><div class='modal-buttons'><button class='text orange' data-a='err'>OK</button></div></div></div>"
    } ?: ""

    private fun dis() = if (App.busy) " disabled" else ""
    private fun isIos() = js("/iPad|iPhone|iPod/.test(navigator.userAgent)") as Boolean
    private fun isStandalone() = js("window.matchMedia('(display-mode: standalone)').matches || window.navigator.standalone === true") as Boolean

    /** Не давати iPhone гасити екран під час гри. */
    private fun keepAwake() {
        val inRoom = App.room != null
        val nav = window.navigator.asDynamic()
        if (inRoom && wakeLock == null && nav.wakeLock != null && document.asDynamic().visibilityState == "visible") {
            wakeLock = 1
            nav.wakeLock.request("screen").then({ l: dynamic -> wakeLock = l; l.addEventListener("release", { wakeLock = null }) }, { _: dynamic -> wakeLock = null })
        }
        if (!inRoom && wakeLock != null && wakeLock != 1) { wakeLock.release(); wakeLock = null }
    }

    // ---------------- Натискання ----------------
    fun handle(action: String) {
        WebSound.unlock()
        val parts = action.split(":")
        val d = App.dialog
        when (parts[0]) {
            "close" -> App.dialog = null
            "err" -> App.error = null
            "banner" -> App.exiled = null
            "rules" -> App.rulesOpen = !App.rulesOpen
            "look" -> App.dialog = Dialog.EditLook(App.look)
            "skin", "hair", "shirt", "face" -> (d as? Dialog.EditLook)?.let {
                val i = parts[1].toInt()
                it.look = when (parts[0]) { "skin" -> it.look.copy(skin = i); "hair" -> it.look.copy(hair = i); "shirt" -> it.look.copy(shirt = i); else -> it.look.copy(face = i) }
            }
            "look-random" -> (d as? Dialog.EditLook)?.let { it.look = Look.random() }
            "look-ok" -> (d as? Dialog.EditLook)?.let { App.dialog = null; App.updateLook(it.look) }
            "create-open" -> App.dialog = Dialog.Create()
            "opt-phobia" -> (d as? Dialog.Create)?.let { it.phobias = !it.phobias }
            "opt-special" -> (d as? Dialog.Create)?.let { it.specials = !it.specials }
            "create-ok" -> (d as? Dialog.Create)?.let { App.dialog = null; App.create(it.phobias, it.specials) }
            "join" -> App.join()
            "invite" -> App.invite()
            "start" -> App.startGame()
            "leave" -> App.leave()
            "close-room" -> App.dialog = Dialog.CloseRoom
            "close-room-ok" -> { App.dialog = null; App.closeRoom() }
            "exit" -> App.dialog = Dialog.Exit
            "sound" -> App.toggleSound()
            "reveal" -> App.dialog = Dialog.Reveal(parts[1], parts[2])
            "reveal-ok" -> (d as? Dialog.Reveal)?.let { App.dialog = null; App.reveal(it.charId, it.key) }
            "vote" -> App.dialog = Dialog.Vote(parts[1])
            "vote-ok" -> (d as? Dialog.Vote)?.let { App.dialog = null; App.vote(it.targetId) }
            "special" -> App.room?.let { App.dialog = Dialog.Special(parts[1], Specials.drawFacts(it)) }
            "sp-target" -> (d as? Dialog.Special)?.target = parts[1]
            "sp-cat" -> (d as? Dialog.Special)?.cat = parts[1]
            "sp-bunker" -> (d as? Dialog.Special)?.bunker = parts[1]
            "sp-keep" -> (d as? Dialog.Special)?.keep = parts[1].toInt()
            "sp-part" -> (d as? Dialog.Special)?.part = parts[1]
            "sp-ok" -> (d as? Dialog.Special)?.let { App.dialog = null; App.playSpecial(it.charId, SpecialArgs(it.target, it.cat, it.bunker, it.keep, it.part, it.drawn)) }
            "ready" -> App.ready()
            "skip" -> App.skip()
            "timer" -> App.startTimer(parts[1].toInt(), parts[2])
            "timer-stop" -> App.stopTimer()
            "newgame" -> App.newGameSameRoom()
            "toggle" -> openState[parts[1]] = !(openState[parts[1]] ?: (App.room?.game?.round == 1))
        }
        render()
    }

    fun install() {
        document.addEventListener("click", { e ->
            val el = (e.target as? Element)?.closest("[data-a]") ?: return@addEventListener
            if ((el as? HTMLElement)?.hasAttribute("disabled") == true) return@addEventListener
            val a = el.getAttribute("data-a")!!
            // тло вікна закриває його лише при натисканні саме на тло
            if (a == "close-bg") { if (e.target == el) handle("close"); return@addEventListener }
            handle(a)
        })
        document.addEventListener("input", { e ->
            val el = e.target as? HTMLInputElement ?: return@addEventListener
            when (el.id) {
                "name" -> App.updateName(el.value)
                "code" -> App.joinCode = el.value.filter { it.isDigit() }
                "server" -> App.updateServer(el.value)
            }
        })
        document.addEventListener("keydown", { e ->
            if (e.asDynamic().key == "Enter" && (e.target as? HTMLInputElement)?.id == "code") handle("join")
        })
        document.addEventListener("visibilitychange", { wakeLock = null; render() })
        // запам'ятати, які розділи відкриті
        document.addEventListener("toggle", { e ->
            val el = e.target as? HTMLElement ?: return@addEventListener
            if (el.tagName.equals("details", true) && el.id.isNotEmpty()) openState[el.id] = el.hasAttribute("open")
        }, js("({capture: true})"))
        window.setInterval({ tickTimer() }, 250)
    }
}

fun main() {
    View.install()
    App.start()
}
