package ua.bunker.game.web

import ua.bunker.game.AvatarItems
import ua.bunker.game.Bio
import ua.bunker.game.Hat
import ua.bunker.game.Look
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Той самий персонаж, що й у застосунку (Avatar.kt), але як SVG для браузера.
 * Координати 100×100 збігаються з Compose-версією.
 */
object AvatarSvg {
    private const val INK = "#1B1B1B"

    private fun css(argb: Long, mul: Double = 1.0, alpha: Double? = null): String {
        val a = alpha ?: (((argb shr 24) and 0xFF) / 255.0)
        val r = (((argb shr 16) and 0xFF) * mul).toInt()
        val g = (((argb shr 8) and 0xFF) * mul).toInt()
        val b = ((argb and 0xFF) * mul).toInt()
        return "rgba($r,$g,$b,${(a * 1000).toInt() / 1000.0})"
    }

    private class B { val sb = StringBuilder(); operator fun plusAssign(s: String) { sb.append(s) } }

    private fun f(v: Double) = ((v * 100).toInt() / 100.0).toString()
    private fun B.circle(c: String, r: Double, x: Double, y: Double, stroke: Double? = null) {
        this += if (stroke == null) "<circle cx='${f(x)}' cy='${f(y)}' r='${f(r)}' fill='$c'/>"
        else "<circle cx='${f(x)}' cy='${f(y)}' r='${f(r)}' fill='none' stroke='$c' stroke-width='${f(stroke)}'/>"
    }
    private fun B.rrect(c: String, x: Double, y: Double, w: Double, h: Double, rx: Double = 0.0) {
        this += "<rect x='${f(x)}' y='${f(y)}' width='${f(w)}' height='${f(h)}' rx='${f(rx)}' fill='$c'/>"
    }
    private fun B.line(c: String, x1: Double, y1: Double, x2: Double, y2: Double, w: Double, round: Boolean = false) {
        this += "<line x1='${f(x1)}' y1='${f(y1)}' x2='${f(x2)}' y2='${f(y2)}' stroke='$c' stroke-width='${f(w)}'${if (round) " stroke-linecap='round'" else ""}/>"
    }
    private fun B.oval(c: String, x: Double, y: Double, w: Double, h: Double, stroke: Double? = null) {
        val a = "cx='${f(x + w / 2)}' cy='${f(y + h / 2)}' rx='${f(w / 2)}' ry='${f(h / 2)}'"
        this += if (stroke == null) "<ellipse $a fill='$c'/>" else "<ellipse $a fill='none' stroke='$c' stroke-width='${f(stroke)}'/>"
    }

    /** Дуга як у Compose drawArc: кути в градусах, 0° — праворуч, за годинниковою стрілкою. */
    private fun B.arc(c: String, start: Double, sweep: Double, center: Boolean, x: Double, y: Double, w: Double, h: Double,
                      stroke: Double? = null, round: Boolean = false) {
        val cx = x + w / 2; val cy = y + h / 2; val rx = w / 2; val ry = h / 2
        fun pt(deg: Double) = (cx + rx * cos(deg * PI / 180)) to (cy + ry * sin(deg * PI / 180))
        val (sx, sy) = pt(start); val (ex, ey) = pt(start + sweep)
        val large = if (sweep > 180) 1 else 0
        val d = (if (center) "M${f(cx)} ${f(cy)} L${f(sx)} ${f(sy)}" else "M${f(sx)} ${f(sy)}") +
            " A${f(rx)} ${f(ry)} 0 $large 1 ${f(ex)} ${f(ey)}" + if (center) " Z" else ""
        this += if (stroke == null) "<path d='$d' fill='$c'/>"
        else "<path d='$d' fill='none' stroke='$c' stroke-width='${f(stroke)}'${if (round) " stroke-linecap='round'" else ""}/>"
    }
    private fun B.emoji(e: String?, x: Double, y: Double, s: Double) {
        if (e == null) return
        this += "<text x='${f(x)}' y='${f(y + s * 0.95)}' font-size='${f(s)}'>${esc(e)}</text>"
    }

    /** SVG персонажа. [size] — розмір у CSS-пікселях. */
    fun svg(look: Look, cards: Map<String, String>, revealed: Set<String>, size: Int, alive: Boolean = true): String {
        fun open(k: String) = if (k in revealed) cards[k] else null
        val bio = Bio.parse(open("bio"))
        val prof = open("prof")
        val health = open("health")?.let { AvatarItems.healthBase(it) }
        val hat = AvatarItems.hat(prof)
        val b = B()

        val skin = css(Look.SKIN_ARGB[look.skin])
        val shirtArgb = Look.SHIRT_ARGB[look.shirt]
        val shirt = css(shirtArgb)
        val old = bio != null && bio.age >= 60
        val hair = if (old) "#D5D5D5" else css(Look.HAIR_ARGB[look.hair])
        val hood = css(shirtArgb, 0.7)

        b.circle("#2B2B2B", 50.0, 50.0, 50.0)
        if (open("phobia") != null) {
            b.circle("#fff", 12.0, 86.0, 12.0); b.circle("#fff", 3.0, 74.0, 25.0); b.circle("#fff", 1.8, 70.0, 30.0)
        }
        if (bio != null && !bio.male) b.rrect(hair, 29.0, 28.0, 42.0, 36.0, 14.0)
        if (bio == null) b.circle(hood, 23.0, 50.0, 39.0)

        val t = 62.0
        val noArm = health == "Відсутня ліва рука"
        b.rrect(shirt, 24.0, t, 52.0, 44.0, 14.0)
        b.rrect(shirt, 74.0, t + 4, 10.0, 26.0, 5.0)
        if (!noArm) b.rrect(shirt, 16.0, t + 4, 10.0, 26.0, 5.0)
        else b.line("rgba(27,27,27,0.5)", 22.0, t + 12, 26.0, t + 12, 1.5)
        b.circle(skin, 4.5, 79.0, t + 30)
        if (!noArm) b.circle(skin, 4.5, 21.0, t + 30)

        if (bio?.pregnant == true) { b.oval(shirt, 36.0, 76.0, 28.0, 22.0); b.oval("rgba(27,27,27,0.15)", 36.0, 76.0, 28.0, 22.0, 1.0) }
        if (hat == Hat.PRIEST) { b.rrect(INK, 40.0, t - 1, 20.0, 7.0, 3.0); b.rrect("#fff", 47.0, t, 6.0, 4.0) }

        b.rrect(skin, 45.0, 52.0, 10.0, 12.0)
        b.circle(skin, 17.0, 50.0, 40.0)

        // обличчя
        val w = 1.6
        when (look.face) {
            3 -> { b.circle(INK, 2.4, 43.0, 38.0); b.circle(INK, 2.4, 57.0, 38.0) }
            4 -> { b.circle(INK, 2.0, 43.0, 38.0); b.line(INK, 54.0, 38.0, 60.0, 38.0, w, true) }
            2 -> { b.line(INK, 40.0, 38.0, 46.0, 38.0, w, true); b.line(INK, 54.0, 38.0, 60.0, 38.0, w, true) }
            else -> { b.circle(INK, 2.0, 43.0, 38.0); b.circle(INK, 2.0, 57.0, 38.0) }
        }
        when (look.face) {
            0 -> b.arc(INK, 20.0, 140.0, false, 42.0, 40.0, 16.0, 9.0, w, true)
            1 -> b.arc("#7A1E1E", 0.0, 180.0, true, 41.0, 42.0, 18.0, 10.0)
            2 -> b.line(INK, 44.0, 48.0, 56.0, 48.0, w, true)
            3 -> b.oval(INK, 47.0, 45.0, 6.0, 7.0)
            4 -> b.arc(INK, 10.0, 100.0, false, 46.0, 40.0, 14.0, 9.0, w, true)
        }
        b.circle("rgba(255,82,82,0.2)", 3.0, 38.0, 44.0); b.circle("rgba(255,82,82,0.2)", 3.0, 62.0, 44.0)
        if (old) {
            b.line("rgba(27,27,27,0.35)", 40.0, 31.0, 47.0, 31.0, 0.9)
            b.line("rgba(27,27,27,0.35)", 53.0, 31.0, 60.0, 31.0, 0.9)
        }

        if (bio != null && (hat == Hat.NONE || hat == Hat.PRIEST || hat == Hat.SPACE)) {
            b += "<path d='M33 40 C33 18 67 18 67 40 C60 30 45 28 33 40 Z' fill='$hair'/>"
        }
        if (bio == null) b.arc(hood, 180.0, 180.0, false, 31.0, 20.0, 38.0, 26.0, 6.0)

        if (health == "Короткозорість") {
            b.circle(INK, 5.0, 43.0, 39.0, 1.3); b.circle(INK, 5.0, 57.0, 39.0, 1.3); b.line(INK, 48.0, 39.0, 52.0, 39.0, 1.3)
        }
        if (health == "Сліпота") b.rrect(INK, 35.0, 35.0, 30.0, 8.0, 3.0)
        if (health != null && health != "Ідеально здоровий" && health != "Короткозорість" && health != "Сліпота")
            b.rrect("#F5D6A8", 57.0, 45.0, 8.0, 3.5, 1.5)

        when (hat) {
            Hat.MEDIC -> { b.arc("#fff", 180.0, 180.0, true, 33.0, 18.0, 34.0, 22.0); b.rrect("#E53935", 48.0, 21.0, 4.0, 10.0); b.rrect("#E53935", 45.0, 24.0, 10.0, 4.0) }
            Hat.HARDHAT -> { b.arc("#FFC107", 180.0, 180.0, true, 32.0, 15.0, 36.0, 30.0); b.rrect("#FFA000", 28.0, 28.0, 44.0, 4.0, 2.0) }
            Hat.CHEF -> { b.rrect("#fff", 37.0, 16.0, 26.0, 13.0); b.circle("#fff", 8.0, 40.0, 14.0); b.circle("#fff", 9.0, 50.0, 10.0); b.circle("#fff", 8.0, 60.0, 14.0) }
            Hat.HELMET -> { b.arc("#556B2F", 180.0, 180.0, true, 30.0, 16.0, 40.0, 32.0); b.rrect("#3E4F22", 29.0, 30.0, 42.0, 3.0, 1.5) }
            Hat.POLICE -> { b.rrect("#1A237E", 33.0, 17.0, 34.0, 10.0, 3.0); b.rrect("#0D1440", 33.0, 26.0, 34.0, 4.0, 2.0); b.circle("#FFD54F", 2.5, 50.0, 22.0) }
            Hat.FIRE -> { b.arc("#D32F2F", 180.0, 180.0, true, 31.0, 15.0, 38.0, 30.0); b.rrect("#B71C1C", 26.0, 29.0, 48.0, 4.0, 2.0); b.circle("#FFD54F", 3.0, 50.0, 22.0) }
            Hat.CAPTAIN -> { b.rrect("#fff", 32.0, 18.0, 36.0, 9.0, 3.0); b.rrect("#263238", 34.0, 26.0, 32.0, 4.0, 2.0); b.circle("#FFC107", 2.2, 50.0, 22.0) }
            Hat.SPACE -> { b.circle("rgba(129,212,250,0.33)", 24.0, 50.0, 40.0); b.circle("#B3E5FC", 24.0, 50.0, 40.0, 2.0) }
            Hat.STRAW -> { b.oval("#D4A84B", 25.0, 25.0, 50.0, 8.0); b.arc("#E6C068", 180.0, 180.0, true, 36.0, 16.0, 28.0, 20.0); b.rrect("#8D6E63", 36.0, 25.0, 28.0, 2.5) }
            Hat.BERET -> { b.oval("#8E24AA", 32.0, 18.0, 38.0, 12.0); b.circle("#6A1B9A", 1.8, 52.0, 17.0) }
            Hat.NONE, Hat.PRIEST -> Unit
        }
        if (bio != null && hat != Hat.NONE && hat != Hat.PRIEST && hat != Hat.SPACE) {
            b.rrect(hair, 33.0, 30.0, 3.0, 7.0); b.rrect(hair, 64.0, 30.0, 3.0, 7.0)
        }

        // предмети з відкритих карток
        b.emoji(AvatarItems.tool(prof), 76.0, 62.0, 15.0)
        b.emoji(AvatarItems.hobby(open("hobby")), 2.0, 62.0, 15.0)
        b.emoji(AvatarItems.bag(open("bag")), 2.0, 82.0, 12.0)
        b.emoji(AvatarItems.fact(open("fact")), 44.0, 78.0, 10.0)
        b.emoji(AvatarItems.phobia(open("phobia")), 79.0, 2.0, 11.0)
        if (health != null && health != "Відсутня ліва рука" && health != "Короткозорість" && health != "Сліпота")
            b.emoji(AvatarItems.health(health), 2.0, 2.0, 11.0)
        if (bio != null) b += "<text x='80' y='94.5' font-size='9' font-weight='bold' fill='#fff'>${bio.age}</text>"
        if (!alive) b += "<text x='30' y='58' font-size='40' fill='#E57373'>✖</text>"

        return "<svg class='avatar' viewBox='0 0 100 100' width='$size' height='$size'" +
            (if (alive) "" else " style='opacity:.45'") + ">" + b.sb + "</svg>"
    }
}
