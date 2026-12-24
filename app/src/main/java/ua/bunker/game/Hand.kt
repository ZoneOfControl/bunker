package ua.bunker.game

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.geometry.Offset
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

// ---------------- Мої картки: смужка, стопка, карусель ----------------

/** Статус гравця одним рядком (для плиток і досьє). */
fun playerStatus(p: Player, g: Game): String = when {
    !p.alive -> tr("exiled", "вигнанець", "изгнанник", "verbannt", "desterrado", "esiliato", "exilado")
    g.phase == "vote" && p.id in g.votes -> tr("✓ voted", "✓ проголосував", "✓ проголосовал", "✓ abgestimmt", "✓ ha votado", "✓ ha votato", "✓ votou")
    g.phase == "reveal" && Logic.mustReveal(p, g) -> tr("revealing…", "відкриває…", "открывает…", "deckt auf…", "revelando…", "sta scoprendo…", "revelando…")
    g.phase == "reveal" -> tr("✓ revealed", "✓ відкрив", "✓ открыл", "✓ aufgedeckt", "✓ ha revelado", "✓ ha scoperto", "✓ revelou")
    (g.phase == "discuss" || g.phase == "result") && p.id in g.ready -> tr("✓ ready", "✓ готовий", "✓ готов", "✓ bereit", "✓ listo", "✓ pronto", "✓ pronto")
    else -> ""
}

/**
 * Компактний рядок «Мої картки»: відкриті — маленькими картками, закриті — стилізованою стопкою.
 * Натиск на стопку розгортає карусель.
 */
@Composable
fun MyStrip(c: Player, g: Game, title: String, onOpenHand: () -> Unit) {
    val opened = c.shownCards().filter { it.first in c.revealed }
    val closedCount = c.shownCards().count { it.first !in c.revealed } +
        if (Specials.card(c.special) != null && !c.specialUsed) 1 else 0
    val urgent = g.phase == "reveal" && Logic.mustReveal(c, g)
    Panel(border = if (urgent) Orange else Pal.Line) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(c.look, c.cards, c.revealed, 40.dp, c.alive)
                Spacer(Modifier.width(10.dp))
                SectionTitle(title + if (!c.alive) tr(" (exiled)", " (вигнанець)", " (изгнанник)", " (verbannt)", " (desterrado)", " (esiliato)", " (exilado)") else "", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Row(
                    Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (opened.isEmpty()) Text(
                        tr("Nothing revealed yet", "Ще нічого не відкрито", "Ещё ничего не открыто", "Noch nichts aufgedeckt", "Aún no hay nada revelado", "Ancora niente di scoperto", "Nada revelado ainda"), color = Pal.Muted, fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                    opened.forEach { (key, _, value) -> GameCard(baseKey(key), value, 62.dp) }
                }
                if (closedCount > 0) {
                    Spacer(Modifier.width(10.dp))
                    CardStack(closedCount, urgent, onOpenHand)
                }
            }
            if (c.specialUsed) Specials.card(c.special)?.let {
                Text(tr("🃏 Played «${it.title}»", "🃏 Зіграно «${it.title}»", "🃏 Сыграно «${it.title}»", "🃏 Gespielt: „${it.title}“", "🃏 Jugada «${it.title}»", "🃏 Giocata «${it.title}»", "🃏 Jogada «${it.title}»"), fontSize = 13.sp, color = Pal.Band, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

/** Стопка закритих карток: три сорочки віялом і лічильник. Пульсує, коли час відкривати. */
@Composable
fun CardStack(count: Int, urgent: Boolean, onClick: () -> Unit) {
    val pulse = if (urgent) {
        val t = rememberInfiniteTransition(label = "stack")
        t.animateFloat(1f, 1.07f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "s").value
    } else 1f
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick)) {
        Box(Modifier.size(width = 78.dp, height = 92.dp).graphicsLayer { scaleX = pulse; scaleY = pulse }, contentAlignment = Alignment.Center) {
            val layers = count.coerceAtMost(3)
            for (i in layers - 1 downTo 0) {
                CardBack(56.dp, Modifier.offset(x = (i * 5).dp, y = (-i * 3).dp).rotate(i * 6f - 4f))
            }
            Text(
                "$count", Modifier.align(Alignment.TopEnd).clip(CircleShape).background(if (urgent) Orange else Pal.PanelHi)
                    .padding(horizontal = 7.dp, vertical = 1.dp),
                color = if (urgent) Pal.Ink else Pal.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            )
        }
        Text(if (urgent) tr("Reveal!", "Відкрити!", "Открыть!", "Aufdecken!", "¡Revelar!", "Scopri!", "Revelar!") else tr("Hidden", "Закриті", "Закрытые", "Verdeckt", "Ocultas", "Coperte", "Ocultas"), fontSize = 11.sp, color = if (urgent) Orange else Pal.Muted)
    }
}

/** Жовтий трикутничок «згорнути». */
@Composable
fun CollapseTriangle(onClick: () -> Unit) {
    Box(Modifier.size(40.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(width = 22.dp, height = 16.dp)) {
            drawPath(Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2, size.height); close() }, Pal.Yellow)
        }
    }
}

/**
 * Рука: карусель моїх закритих карток. Свайп центральної картки вгору — відкрити її
 * (або зіграти особливу умову). Над каруселлю — відкриті картки дрібно.
 */
@Composable
fun MyHand(
    c: Player,
    g: Game,
    title: String,
    onReveal: (String) -> Unit,
    onPlay: () -> Unit,
    onCollapse: (() -> Unit)?,
    switcher: (@Composable () -> Unit)? = null,
    maxCard: Dp = 230.dp, // ширина картки в каруселі; менше — щоб рука влазила по висоті
) {
    val allowed = if (g.phase == "reveal" && c.alive) Logic.allowedToReveal(c, g) else emptyList()
    val cards = c.shownCards()
    val opened = cards.filter { it.first in c.revealed }
    val special = Specials.card(c.special)?.takeIf { !c.specialUsed }
    val pages: List<Pair<String, String>> = cards.filter { it.first !in c.revealed }.map { it.first to it.third } +
        (if (special != null) listOf(SPECIAL to special.title) else emptyList())

    Panel(border = Orange.copy(alpha = 0.8f), stripes = true) {
        Column(Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle(title + if (!c.alive) tr(" (exiled)", " (вигнанець)", " (изгнанник)", " (verbannt)", " (desterrado)", " (esiliato)", " (exilado)") else "", Modifier.weight(1f))
                if (onCollapse != null) CollapseTriangle(onCollapse)
            }
            switcher?.invoke()
            if (opened.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(end = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    opened.forEach { (key, _, value) -> GameCard(baseKey(key), value, 58.dp) }
                }
            }
            Spacer(Modifier.height(10.dp))
            if (pages.isEmpty()) {
                Text(tr("All cards are already revealed", "Усі картки вже відкриті", "Все карты уже открыты", "Alle Karten sind schon aufgedeckt", "Todas las cartas ya están reveladas", "Tutte le carte sono già scoperte", "Todas as cartas já foram reveladas"), color = Pal.Muted, modifier = Modifier.padding(vertical = 24.dp).fillMaxWidth(), textAlign = TextAlign.Center)
                return@Column
            }
            val pager = rememberPagerState(pageCount = { pages.size })
            // Коли час відкривати — одразу показати першу дозволену картку
            val firstAllowed = pages.indexOfFirst { it.first in allowed }
            LaunchedEffect(allowed.joinToString()) {
                if (firstAllowed >= 0 && (pages.getOrNull(pager.currentPage)?.first ?: "") !in allowed) pager.animateScrollToPage(firstAllowed)
            }
            BoxWithConstraints(Modifier.fillMaxWidth().padding(end = 8.dp)) {
                val cw = min(maxWidth * 0.6f, maxCard)
                HorizontalPager(
                    pager, Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = (maxWidth - cw) / 2),
                    pageSpacing = 10.dp,
                    key = { pages.getOrNull(it)?.first ?: "page-$it" },
                ) { i ->
                    val (key, value) = pages.getOrNull(i) ?: return@HorizontalPager
                    val off = ((pager.currentPage - i) + pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                    val isSpecial = key == SPECIAL
                    val canSwipe = i == pager.currentPage && (isSpecial || key in allowed)
                    Box(
                        Modifier.fillMaxWidth().padding(top = 30.dp).graphicsLayer {
                            val s = 1f - 0.18f * off
                            scaleX = s; scaleY = s; alpha = 1f - 0.45f * off
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        SwipeUp(canSwipe, onSwiped = { if (isSpecial) onPlay() else onReveal(key) }) {
                            if (isSpecial && special != null) SpecialHandCard(special, cw)
                            else GameCard(
                                baseKey(key), value, cw,
                                tag = if (key in allowed) tr("can reveal", "можна відкрити", "можно открыть", "aufdeckbar", "se puede revelar", "puoi scoprirla", "pode revelar") else tr("only you", "тільки ти", "только ты", "nur du", "solo tú", "solo tu", "só você"),
                                tagIcon = if (key in allowed) Icons.Default.LockOpen else Icons.Default.Lock,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            val cur = pages.getOrNull(pager.currentPage)?.first ?: ""
            val hint = when {
                cur == SPECIAL -> tr("↑ Swipe up to play. Any time, even after exile", "↑ Свайпни вгору, щоб зіграти. Можна будь-коли, навіть після вигнання", "↑ Свайпни вверх, чтобы сыграть. Можно когда угодно, даже после изгнания", "↑ Nach oben wischen zum Spielen. Jederzeit, sogar nach der Verbannung", "↑ Desliza hacia arriba para jugar. Cuando quieras, incluso tras el destierro", "↑ Scorri in alto per giocare. In qualsiasi momento, anche dopo l'esilio", "↑ Deslize para cima para jogar. A qualquer momento, até depois do exílio")
                cur in allowed -> tr("↑ Swipe the card up to reveal it", "↑ Свайпни картку вгору, щоб відкрити", "↑ Свайпни карту вверх, чтобы открыть", "↑ Karte nach oben wischen zum Aufdecken", "↑ Desliza la carta hacia arriba para revelarla", "↑ Scorri la carta in alto per scoprirla", "↑ Deslize a carta para cima para revelar")
                allowed.isNotEmpty() -> tr("You can reveal now: ", "Зараз можна відкрити: ", "Сейчас можно открыть: ", "Jetzt aufdeckbar: ", "Ahora puedes revelar: ", "Ora puoi scoprire: ", "Agora você pode revelar: ") + allowed.joinToString { categoryLabel(baseKey(it)).lowercase() }
                else -> tr("Scroll to browse", "Гортай, щоб переглянути", "Листай, чтобы посмотреть", "Blättern zum Ansehen", "Desliza para ver", "Scorri per guardare", "Deslize para ver")
            }
            Text(hint, color = if (cur == SPECIAL || cur in allowed) Orange else Pal.Muted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(end = 8.dp))
            Row(Modifier.fillMaxWidth().padding(top = 6.dp, end = 8.dp), horizontalArrangement = Arrangement.Center) {
                pages.forEachIndexed { i, (k, _) ->
                    Box(
                        Modifier.padding(horizontal = 3.dp).size(if (i == pager.currentPage) 9.dp else 6.dp).clip(CircleShape)
                            .background(if (k == SPECIAL) Pal.Red else if (i == pager.currentPage) Orange else Pal.Line),
                    )
                }
            }
        }
    }
}

/** Обгортка: картку можна потягнути вгору; далеко — спрацьовує [onSwiped], інакше повертається. */
@Composable
fun SwipeUp(enabled: Boolean, onSwiped: () -> Unit, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val swiped by rememberUpdatedState(onSwiped)
    val dy = remember { Animatable(0f) }
    val threshold = with(LocalDensity.current) { 80.dp.toPx() }
    val hint = if (enabled) {
        val t = rememberInfiniteTransition(label = "hint")
        t.animateFloat(0f, -8f, infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "h").value
    } else 0f
    // Зовнішня рамка стоїть на місці й ловить жести, рухається лише картка всередині:
    // інакше піднята картка виїжджає з-під курсора і решта свайпу її не досягає
    Box(
        Modifier
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectVerticalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            if (dy.value < -threshold) {
                                dy.animateTo(-threshold * 5, tween(200))
                                swiped()
                                dy.snapTo(0f)
                            } else dy.animateTo(0f, spring(dampingRatio = 0.6f))
                        }
                    },
                    onDragCancel = { scope.launch { dy.animateTo(0f) } },
                ) { change, amount ->
                    change.consume()
                    scope.launch { dy.snapTo((dy.value + amount).coerceIn(-threshold * 3, 0f)) }
                }
            }
            // Mac: свайп двома пальцями вгору по тачпаду приходить як прокрутка.
            // Картка їде за пальцями; коли прокрутка стихла — або відкриваємо, або повертаємо.
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                val step = 10.dp.toPx()
                val far = threshold * 2 // на тачпаді вдвічі довше: можна передумати й опустити картку
                var settle: Job? = null
                var cooldown = false // після відкриття: чекаємо, поки стихне інерція
                var last = 0L
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent()
                        if (e.type != PointerEventType.Scroll) continue
                        val d = e.changes.fold(Offset.Zero) { s, c -> s + c.scrollDelta }
                        if (d.y.absoluteValue <= d.x.absoluteValue) continue // горизонталь — каруселі
                        if (d.y < 0 && dy.value == 0f) continue // прокрутка вгору — списку, не картці
                        e.changes.forEach { it.consume() }
                        val now = e.changes.first().uptimeMillis
                        val gap = now - last
                        last = now
                        if (cooldown) { if (gap < 300) continue else cooldown = false }
                        settle?.cancel()
                        scope.launch { dy.snapTo((dy.value - d.y * step).coerceIn(-threshold * 3, 0f)) }
                        settle = scope.launch {
                            delay(150)
                            if (dy.value < -far) {
                                cooldown = true
                                dy.animateTo(-threshold * 5, tween(200))
                                swiped()
                                dy.snapTo(0f)
                            } else dy.animateTo(0f, spring(dampingRatio = 0.6f))
                        }
                    }
                }
            },
    ) {
        Box(
            Modifier
                .offset { IntOffset(0, (dy.value + if (dy.value == 0f) hint * density else 0f).roundToInt()) }
                .graphicsLayer { alpha = 1f - (-dy.value / (threshold * 4)).coerceIn(0f, 0.7f) },
        ) { content() }
    }
}

/**
 * Особлива умова в каруселі — різко інша: червона трафаретна рамка, «засекречений» штамп,
 * текст замість іконки і червоне пульсуюче світіння.
 */
@Composable
fun SpecialHandCard(sc: SpecialCard, width: Dp) {
    val f = LocalFonts.current
    val w = width.value
    val glow = rememberInfiniteTransition(label = "glow").animateFloat(0.35f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "g").value
    Box(
        Modifier.width(width).height(width * 1.36f)
            .border(BorderStroke(3.dp, Pal.Red.copy(alpha = glow)), CardShape)
            .padding(3.dp)
            .clip(CardShape)
            .drawWithCache {
                val step = 18f
                onDrawBehind {
                    drawRect(Color(0xFF1A0B0A))
                    var x = -size.height
                    while (x < size.width) {
                        drawPath(Path().apply { moveTo(x, size.height); lineTo(x + size.height, 0f); lineTo(x + size.height + step, 0f); lineTo(x + step, size.height); close() }, Pal.Red.copy(alpha = 0.10f))
                        x += step * 2
                    }
                }
            },
    ) {
        Column(Modifier.fillMaxSize().padding((w * 0.06f).dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Bolt, null, tint = Pal.Red, modifier = Modifier.size((w * 0.11f).dp))
                Text(tr(" SPECIAL CONDITION", " ОСОБЛИВА УМОВА", " ОСОБОЕ УСЛОВИЕ", " SONDERBEDINGUNG", " CONDICIÓN ESPECIAL", " CONDIZIONE SPECIALE", " CONDIÇÃO ESPECIAL"), fontFamily = f.glitch, color = Pal.Red, fontSize = (w * 0.056f).sp, maxLines = 1)
            }
            Spacer(Modifier.height((w * 0.04f).dp))
            Text(
                sc.title.uppercase(), fontFamily = f.display, fontWeight = FontWeight.Bold, color = Pal.Plaster,
                fontSize = (w * 0.095f).sp, lineHeight = (w * 0.11f).sp, maxLines = 3, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height((w * 0.03f).dp))
            Text(sc.text, color = Pal.Text, fontSize = (w * 0.058f).sp, lineHeight = (w * 0.075f).sp, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
        Text(
            tr("CLASSIFIED", "ЗАСЕКРЕЧЕНО", "СЕКРЕТНО", "GEHEIM", "CLASIFICADO", "RISERVATO", "CONFIDENCIAL"), Modifier.align(Alignment.BottomEnd).padding((w * 0.05f).dp).rotate(-12f)
                .border(2.dp, Pal.Red, RoundedCornerShapeSmall).padding(horizontal = 6.dp, vertical = 2.dp),
            fontFamily = f.display, fontWeight = FontWeight.Bold, color = Pal.Red, fontSize = (w * 0.06f).sp, letterSpacing = 1.sp,
        )
    }
}

private val RoundedCornerShapeSmall = androidx.compose.foundation.shape.RoundedCornerShape(4.dp)

// ---------------- Суперники: плитки й досьє ----------------

/** Маленька плитка гравця: аватар, ім'я, статус. Натиск — досьє; у голосуванні — кнопка «Проти». */
@Composable
fun PlayerTile(
    p: Player, g: Game, myId: String, canVote: Boolean, voted: Boolean,
    onOpen: () -> Unit, onVote: () -> Unit, away: Boolean = false,
) {
    val mine = p.owner == myId
    Panel(
        Modifier.fillMaxWidth().clickable(onClick = onOpen),
        color = if (p.alive) Pal.Panel else Color(0xFF2A1714),
        border = when { voted -> Bad; !p.alive -> Pal.Red.copy(alpha = 0.6f); mine -> Orange.copy(alpha = 0.7f); else -> Pal.Line },
    ) {
        Column(Modifier.padding(8.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.alpha(if (p.alive) 1f else 0.6f)) { Avatar(p.look, p.cards, p.revealed, 56.dp, p.alive) }
            Text(
                p.name + if (mine) tr(" (you)", " (ти)", " (ты)", " (du)", " (tú)", " (tu)", " (você)") else "", fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold,
                fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (p.alive) Pal.Text else Bad,
            )
            val st = playerStatus(p, g)
            if (away) Text(tr("📵 offline", "📵 без зв'язку", "📵 без связи", "📵 offline", "📵 sin conexión", "📵 offline", "📵 sem conexão"), fontSize = 11.sp, color = Bad, maxLines = 1)
            else Text(st.ifEmpty { tr("${p.revealed.size} open", "${p.revealed.size} відкр.", "${p.revealed.size} откр.", "${p.revealed.size} offen", "${p.revealed.size} rev.", "${p.revealed.size} scop.", "${p.revealed.size} rev.") }, fontSize = 11.sp, color = Pal.Muted, maxLines = 1)
            if (canVote) {
                Spacer(Modifier.height(4.dp))
                Text(
                    if (voted) tr("Your vote ✓", "Твій голос ✓", "Твой голос ✓", "Deine Stimme ✓", "Tu voto ✓", "Il tuo voto ✓", "Seu voto ✓") else tr("AGAINST", "ПРОТИ", "ПРОТИВ", "DAGEGEN", "EN CONTRA", "CONTRO", "CONTRA"),
                    Modifier.fillMaxWidth().clip(chamfer(6.dp)).background(if (voted) Bad else Color.Transparent)
                        .border(1.dp, Bad, chamfer(6.dp)).clickable(onClick = onVote).padding(vertical = 4.dp),
                    color = if (voted) Pal.Ink else Bad, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Досьє гравця: велика аватарка, відкриті картки, зіграна умова, голосування. */
@Composable
fun PlayerDossier(
    p: Player, g: Game, myId: String, canVote: Boolean, voted: Boolean,
    onVote: () -> Unit, onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Panel(Modifier.widthIn(max = 420.dp).fillMaxWidth(), border = if (p.alive) Orange else Pal.Red, stripes = true) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("DOSSIER", "ДОСЬЄ", "ДОСЬЕ", "AKTE", "EXPEDIENTE", "DOSSIER", "DOSSIÊ"), fontFamily = LocalFonts.current.glitch, color = Orange, fontSize = 20.sp, modifier = Modifier.weight(1f))
                    IconButton(onDismiss) { Icon(Icons.Default.Close, tr("Close", "Закрити", "Закрыть", "Schließen", "Cerrar", "Chiudi", "Fechar")) }
                }
                Avatar(p.look, p.cards, p.revealed, 150.dp, p.alive)
                Spacer(Modifier.height(8.dp))
                Text(
                    p.name + if (p.owner == myId) tr(" (you)", " (ти)", " (ты)", " (du)", " (tú)", " (tu)", " (você)") else "", fontFamily = LocalFonts.current.display,
                    fontWeight = FontWeight.Bold, fontSize = 24.sp, color = if (p.alive) Pal.Text else Bad,
                )
                playerStatus(p, g).takeIf { it.isNotEmpty() }?.let { Text(it, color = Pal.Muted, fontSize = 13.sp) }
                Spacer(Modifier.height(10.dp))
                Column(Modifier.fillMaxWidth()) {
                    val cards = p.shownCards()
                    val shown = cards.filter { it.first in p.revealed }
                    if (shown.isEmpty()) Text(tr("Hasn't revealed anything yet", "Ще нічого не відкрив", "Ещё ничего не открыл", "Hat noch nichts aufgedeckt", "Aún no ha revelado nada", "Non ha ancora scoperto nulla", "Ainda não revelou nada"), color = Pal.Muted, fontSize = 14.sp)
                    shown.forEach { (key, label, value) -> CardChip(baseKey(key), label, value) }
                    val hidden = cards.size - shown.size
                    if (hidden > 0) Text(tr("Still hidden: $hidden", "Закрито ще: $hidden", "Закрыто ещё: $hidden", "Noch verdeckt: $hidden", "Aún ocultas: $hidden", "Ancora coperte: $hidden", "Ainda ocultas: $hidden"), color = Pal.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                    if (p.specialUsed) Specials.card(p.special)?.let {
                        Text(tr("🃏 Played «${it.title}»", "🃏 Зіграв «${it.title}»", "🃏 Сыграл «${it.title}»", "🃏 Hat „${it.title}“ gespielt", "🃏 Jugó «${it.title}»", "🃏 Ha giocato «${it.title}»", "🃏 Jogou «${it.title}»"), fontSize = 13.sp, color = Pal.Band, modifier = Modifier.padding(top = 6.dp))
                    }
                }
                if (canVote) {
                    Spacer(Modifier.height(12.dp))
                    GOutlinedButton({ onVote() }, Modifier.fillMaxWidth(), border = BorderStroke(1.dp, Bad)) {
                        Text(if (voted) tr("Your vote ✓", "Твій голос ✓", "Твой голос ✓", "Deine Stimme ✓", "Tu voto ✓", "Il tuo voto ✓", "Seu voto ✓") else tr("Vote against", "Голосувати проти", "Голосовать против", "Dagegen stimmen", "Votar en contra", "Vota contro", "Votar contra"), color = Bad)
                    }
                }
            }
        }
    }
}

// ---------------- Катастрофа й укриття: компактний рядок ----------------

/** Дві невеликі плашки «Катастрофа» і «Укриття»; тап — повний текст у вікні. */
@Composable
fun CompactWorldRow(g: Game, bunker: @Composable () -> Unit) {
    var show by remember { mutableStateOf<String?>(null) }
    val openCards = g.round.coerceAtMost(g.bunkerCards.size) + g.bunkerExtra.size
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WorldChip("catastrophe", Icons.Default.Warning, tr("Catastrophe", "Катастрофа", "Катастрофа", "Katastrophe", "Catástrofe", "Catastrofe", "Catástrofe"), g.catastropheTitle, Modifier.weight(1f)) { show = "c" }
        WorldChip("bunker", Icons.Default.Shield, tr("Shelter", "Укриття", "Убежище", "Schutzraum", "Refugio", "Rifugio", "Abrigo"), tr("Cards: $openCards of ${g.bunkerCards.size + g.bunkerExtra.size}", "Картки: $openCards з ${g.bunkerCards.size + g.bunkerExtra.size}", "Карты: $openCards из ${g.bunkerCards.size + g.bunkerExtra.size}", "Karten: $openCards von ${g.bunkerCards.size + g.bunkerExtra.size}", "Cartas: $openCards de ${g.bunkerCards.size + g.bunkerExtra.size}", "Carte: $openCards di ${g.bunkerCards.size + g.bunkerExtra.size}", "Cartas: $openCards de ${g.bunkerCards.size + g.bunkerExtra.size}"), Modifier.weight(1f)) { show = "b" }
    }
    show?.let { which ->
        Dialog(onDismissRequest = { show = null }) {
            Box(Modifier.widthIn(max = 480.dp).heightIn(max = 640.dp).verticalScroll(rememberScrollState())) {
                if (which == "c") WideCard("catastrophe", g.catastropheTitle, Modifier.clickable { show = null }) {
                    Spacer(Modifier.height(4.dp)); Text(g.catastropheDescription, fontSize = 14.sp, color = Pal.Text)
                } else Box(Modifier.clickable { show = null }) { bunker() }
            }
        }
    }
}

@Composable
private fun WorldChip(cat: String, icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.fillMaxHeight().clip(chamfer(8.dp)).background(Pal.Panel).border(1.5.dp, Pal.frame(cat), chamfer(8.dp))
            .clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Pal.frame(cat), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f)) {
            Text(label.uppercase(), fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Pal.Muted, letterSpacing = 0.5.sp)
            Text(value, fontSize = 13.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Text("▾", color = Orange, fontSize = 14.sp)
    }
}
