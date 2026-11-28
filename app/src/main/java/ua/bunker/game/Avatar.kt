package ua.bunker.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Кольори для Compose (дані — у спільному AvatarData.kt)
val Look.Companion.SKINS get() = SKIN_ARGB.map { Color(it) }
val Look.Companion.HAIRS get() = HAIR_ARGB.map { Color(it) }
val Look.Companion.SHIRTS get() = SHIRT_ARGB.map { Color(it) }

// ---------------- Малювання ----------------

private val Ink = Color(0xFF1B1B1B)

/**
 * Мальований персонаж. Спочатку — лише обрана зовнішність у капюшоні;
 * кожна відкрита картка щось додає: «Вік і стать» знімає капюшон (зачіска, вік, вагітність),
 * професія — головний убір і інструмент, хобі й багаж — предмети, здоров'я — значок,
 * фобія — «бульбашка думок», факт — медалька на грудях.
 */
@Composable
fun Avatar(look: Look, cards: Map<String, String>, revealed: Set<String>, size: Dp, alive: Boolean = true) {
    fun open(k: String) = if (k in revealed) cards[k] else null
    val bio = Bio.parse(open("bio"))
    val prof = open("prof")
    val health = open("health")?.let { AvatarItems.healthBase(it) }
    val u = size.value / 100f // одна «одиниця» малюнка в dp

    Box(Modifier.size(size).alpha(if (alive) 1f else 0.45f)) {
        Canvas(Modifier.fillMaxSize()) {
            drawCharacter(look, bio, AvatarItems.hat(prof), health, open("phobia") != null)
        }

        @Composable
        fun Emoji(e: String?, x: Float, y: Float, s: Float) {
            if (e == null) return
            Text(e, fontSize = (s * u).sp, textAlign = TextAlign.Center,
                modifier = Modifier.offset((x * u).dp, (y * u).dp))
        }
        Emoji(AvatarItems.tool(prof), 76f, 62f, 15f)              // права рука
        Emoji(AvatarItems.hobby(open("hobby")), 2f, 62f, 15f)       // ліва рука
        Emoji(AvatarItems.bag(open("bag")), 2f, 82f, 12f)           // біля ніг
        Emoji(AvatarItems.fact(open("fact")), 44f, 78f, 10f)        // медалька
        Emoji(AvatarItems.phobia(open("phobia")), 79f, 2f, 11f)     // бульбашка думок
        if (health != null && health != "Відсутня ліва рука" && health != "Короткозорість" && health != "Сліпота")
            Emoji(AvatarItems.health(health), 2f, 2f, 11f)
        if (bio != null) Text("${bio.age}", fontSize = (9 * u).sp, fontWeight = FontWeight.Bold, color = Color.White,
            modifier = Modifier.offset((80 * u).dp, (86 * u).dp))
        if (!alive) Text("✖", fontSize = (40 * u).sp, color = Bad, modifier = Modifier.offset((30 * u).dp, (20 * u).dp))
    }
}

/** Малюнок у системі координат 100×100. */
private fun DrawScope.drawCharacter(look: Look, bio: Bio?, hat: Hat, health: String?, thinking: Boolean) {
    val k = size.minDimension / 100f
    fun o(x: Float, y: Float) = Offset(x * k, y * k)
    fun sz(w: Float, h: Float) = Size(w * k, h * k)
    fun r(v: Float) = v * k

    val skin = Look.SKINS[look.skin]
    val shirt = Look.SHIRTS[look.shirt]
    val old = bio != null && bio.age >= 60
    val hairColor = if (old) Color(0xFFD5D5D5) else Look.HAIRS[look.hair]
    val hood = shirt.copy(red = shirt.red * 0.7f, green = shirt.green * 0.7f, blue = shirt.blue * 0.7f)

    // фон
    drawCircle(Color(0xFF2B2B2B), r(50f), o(50f, 50f))

    // бульбашка думок (фобія)
    if (thinking) {
        drawCircle(Color.White, r(12f), o(86f, 12f))
        drawCircle(Color.White, r(3f), o(74f, 25f))
        drawCircle(Color.White, r(1.8f), o(70f, 30f))
    }

    // довге волосся позаду голови (жінка)
    if (bio != null && !bio.male) {
        drawRoundRect(hairColor, o(29f, 28f), sz(42f, 36f), CornerRadius(r(14f)))
    }
    // капюшон, поки «Вік і стать» не відкрито
    if (bio == null) drawCircle(hood, r(23f), o(50f, 39f))

    // тулуб і руки
    val torsoTop = 62f
    drawRoundRect(shirt, o(24f, torsoTop), sz(52f, 44f), CornerRadius(r(14f)))
    drawRoundRect(shirt, o(78f - 4f, torsoTop + 4f), sz(10f, 26f), CornerRadius(r(5f)))   // права (з боку глядача)
    if (health != "Відсутня ліва рука")
        drawRoundRect(shirt, o(16f, torsoTop + 4f), sz(10f, 26f), CornerRadius(r(5f)))
    else drawLine(Ink.copy(alpha = 0.5f), o(22f, torsoTop + 12f), o(26f, torsoTop + 12f), r(1.5f))
    drawCircle(skin, r(4.5f), o(79f, torsoTop + 30f))
    if (health != "Відсутня ліва рука") drawCircle(skin, r(4.5f), o(21f, torsoTop + 30f))

    // вагітність
    if (bio?.pregnant == true) drawOval(shirt.copy(alpha = 1f), o(36f, 76f), sz(28f, 22f))
    if (bio?.pregnant == true) drawOval(Ink.copy(alpha = 0.15f), o(36f, 76f), sz(28f, 22f), style = Stroke(r(1f)))

    // комірець священника
    if (hat == Hat.PRIEST) {
        drawRoundRect(Ink, o(40f, torsoTop - 1f), sz(20f, 7f), CornerRadius(r(3f)))
        drawRect(Color.White, o(47f, torsoTop), sz(6f, 4f))
    }

    // шия і голова
    drawRect(skin, o(45f, 52f), sz(10f, 12f))
    drawCircle(skin, r(17f), o(50f, 40f))

    // обличчя
    drawFace(look.face, old)

    // зачіска
    if (bio != null && hat == Hat.NONE || bio != null && hat == Hat.PRIEST || bio != null && hat == Hat.SPACE) {
        val p = Path().apply {
            moveTo(33f * k, 40f * k)
            cubicTo(33f * k, 18f * k, 67f * k, 18f * k, 67f * k, 40f * k)
            cubicTo(60f * k, 30f * k, 45f * k, 28f * k, 33f * k, 40f * k)
            close()
        }
        drawPath(p, hairColor)
    }
    if (bio == null) {
        // край капюшона над лобом
        drawArc(hood, 180f, 180f, false, o(31f, 20f), sz(38f, 26f), style = Stroke(r(6f)))
    }

    // окуляри зі здоров'я
    if (health == "Короткозорість") {
        drawCircle(Ink, r(5f), o(43f, 39f), style = Stroke(r(1.3f)))
        drawCircle(Ink, r(5f), o(57f, 39f), style = Stroke(r(1.3f)))
        drawLine(Ink, o(48f, 39f), o(52f, 39f), r(1.3f))
    }
    if (health == "Сліпота") drawRoundRect(Ink, o(35f, 35f), sz(30f, 8f), CornerRadius(r(3f)))
    // пластир, якщо є хвороба
    if (health != null && health != "Ідеально здоровий" && health != "Короткозорість" && health != "Сліпота") {
        drawRoundRect(Color(0xFFF5D6A8), o(57f, 45f), sz(8f, 3.5f), CornerRadius(r(1.5f)))
    }

    drawHat(hat, if (bio != null) hairColor else null)
}

private fun DrawScope.drawFace(face: Int, old: Boolean) {
    val k = size.minDimension / 100f
    fun o(x: Float, y: Float) = Offset(x * k, y * k)
    fun sz(w: Float, h: Float) = Size(w * k, h * k)
    val w = 1.6f * k
    when (face) {
        3 -> { drawCircle(Ink, 2.4f * k, o(43f, 38f)); drawCircle(Ink, 2.4f * k, o(57f, 38f)) }
        4 -> { drawCircle(Ink, 2f * k, o(43f, 38f)); drawLine(Ink, o(54f, 38f), o(60f, 38f), w, StrokeCap.Round) }
        2 -> { drawLine(Ink, o(40f, 38f), o(46f, 38f), w, StrokeCap.Round); drawLine(Ink, o(54f, 38f), o(60f, 38f), w, StrokeCap.Round) }
        else -> { drawCircle(Ink, 2f * k, o(43f, 38f)); drawCircle(Ink, 2f * k, o(57f, 38f)) }
    }
    when (face) {
        0 -> drawArc(Ink, 20f, 140f, false, o(42f, 40f), sz(16f, 9f), style = Stroke(w, cap = StrokeCap.Round))
        1 -> drawArc(Color(0xFF7A1E1E), 0f, 180f, true, o(41f, 42f), sz(18f, 10f))
        2 -> drawLine(Ink, o(44f, 48f), o(56f, 48f), w, StrokeCap.Round)
        3 -> drawOval(Ink, o(47f, 45f), sz(6f, 7f))
        4 -> drawArc(Ink, 10f, 100f, false, o(46f, 40f), sz(14f, 9f), style = Stroke(w, cap = StrokeCap.Round))
    }
    // рум'янець
    drawCircle(Color(0x33FF5252), 3f * k, o(38f, 44f)); drawCircle(Color(0x33FF5252), 3f * k, o(62f, 44f))
    if (old) {
        drawLine(Ink.copy(alpha = 0.35f), o(40f, 31f), o(47f, 31f), 0.9f * k)
        drawLine(Ink.copy(alpha = 0.35f), o(53f, 31f), o(60f, 31f), 0.9f * k)
    }
}

private fun DrawScope.drawHat(hat: Hat, hair: Color?) {
    val k = size.minDimension / 100f
    fun o(x: Float, y: Float) = Offset(x * k, y * k)
    fun sz(w: Float, h: Float) = Size(w * k, h * k)
    fun cr(v: Float) = CornerRadius(v * k)
    when (hat) {
        Hat.MEDIC -> {
            drawArc(Color.White, 180f, 180f, true, o(33f, 18f), sz(34f, 22f))
            drawRect(Color(0xFFE53935), o(48f, 21f), sz(4f, 10f)); drawRect(Color(0xFFE53935), o(45f, 24f), sz(10f, 4f))
        }
        Hat.HARDHAT -> {
            drawArc(Color(0xFFFFC107), 180f, 180f, true, o(32f, 15f), sz(36f, 30f))
            drawRoundRect(Color(0xFFFFA000), o(28f, 28f), sz(44f, 4f), cr(2f))
        }
        Hat.CHEF -> {
            drawRect(Color.White, o(37f, 16f), sz(26f, 13f))
            drawCircle(Color.White, 8f * k, o(40f, 14f)); drawCircle(Color.White, 9f * k, o(50f, 10f)); drawCircle(Color.White, 8f * k, o(60f, 14f))
        }
        Hat.HELMET -> {
            drawArc(Color(0xFF556B2F), 180f, 180f, true, o(30f, 16f), sz(40f, 32f))
            drawRoundRect(Color(0xFF3E4F22), o(29f, 30f), sz(42f, 3f), cr(1.5f))
        }
        Hat.POLICE -> {
            drawRoundRect(Color(0xFF1A237E), o(33f, 17f), sz(34f, 10f), cr(3f))
            drawRoundRect(Color(0xFF0D1440), o(33f, 26f), sz(34f, 4f), cr(2f))
            drawCircle(Color(0xFFFFD54F), 2.5f * k, o(50f, 22f))
        }
        Hat.FIRE -> {
            drawArc(Color(0xFFD32F2F), 180f, 180f, true, o(31f, 15f), sz(38f, 30f))
            drawRoundRect(Color(0xFFB71C1C), o(26f, 29f), sz(48f, 4f), cr(2f))
            drawCircle(Color(0xFFFFD54F), 3f * k, o(50f, 22f))
        }
        Hat.CAPTAIN -> {
            drawRoundRect(Color.White, o(32f, 18f), sz(36f, 9f), cr(3f))
            drawRoundRect(Color(0xFF263238), o(34f, 26f), sz(32f, 4f), cr(2f))
            drawCircle(Color(0xFFFFC107), 2.2f * k, o(50f, 22f))
        }
        Hat.SPACE -> {
            drawCircle(Color(0x5581D4FA), 24f * k, o(50f, 40f))
            drawCircle(Color(0xFFB3E5FC), 24f * k, o(50f, 40f), style = Stroke(2f * k))
        }
        Hat.STRAW -> {
            drawOval(Color(0xFFD4A84B), o(25f, 25f), sz(50f, 8f))
            drawArc(Color(0xFFE6C068), 180f, 180f, true, o(36f, 16f), sz(28f, 20f))
            drawRect(Color(0xFF8D6E63), o(36f, 25f), sz(28f, 2.5f))
        }
        Hat.BERET -> {
            drawOval(Color(0xFF8E24AA), o(32f, 18f), sz(38f, 12f))
            drawCircle(Color(0xFF6A1B9A), 1.8f * k, o(52f, 17f))
        }
        Hat.NONE, Hat.PRIEST -> Unit
    }
    // з-під головного убору видно трохи волосся
    if (hair != null && hat != Hat.NONE && hat != Hat.PRIEST && hat != Hat.SPACE) {
        drawRect(hair, o(33f, 30f), sz(3f, 7f)); drawRect(hair, o(64f, 30f), sz(3f, 7f))
    }
}

// ---------------- Вибір зовнішності ----------------

@Composable
fun AvatarPreview(look: Look, size: Dp = 96.dp) = Avatar(look, emptyMap(), emptySet(), size)
