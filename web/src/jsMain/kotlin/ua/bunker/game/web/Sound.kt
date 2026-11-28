package ua.bunker.game.web

import ua.bunker.game.Sound

/** Ті самі сигнали, що й на Mac (Synth), через Web Audio. */
object WebSound {
    private var ctx: dynamic = null

    /** iPhone дозволяє звук лише після дотику — викликаємо при першому натисканні. */
    fun unlock() {
        if (ctx == null) {
            val C = js("window.AudioContext || window.webkitAudioContext")
            if (C != null) ctx = js("new C()")
        }
        ctx?.resume()
    }

    fun play(s: Sound) {
        val c = ctx ?: return
        val notes = when (s) {
            Sound.TURN -> listOf(880 to 90, 1320 to 120)
            Sound.VOTE -> listOf(523 to 120, 659 to 120, 784 to 180)
            Sound.CARD -> listOf(1047 to 70, 1319 to 70, 1568 to 140)
            Sound.EXILE -> listOf(392 to 220, 311 to 220, 233 to 420)
            Sound.TIMER -> listOf(988 to 150, 0 to 80, 988 to 150, 0 to 80, 988 to 300)
        }
        var t: Double = c.currentTime as Double
        for ((hz, ms) in notes) {
            val d = ms / 1000.0
            if (hz > 0) {
                val o = c.createOscillator(); val g = c.createGain()
                o.frequency.value = hz; o.type = "sine"
                g.gain.setValueAtTime(0.0001, t)
                g.gain.exponentialRampToValueAtTime(0.25, t + 0.01)
                g.gain.exponentialRampToValueAtTime(0.0001, t + d)
                o.connect(g); g.connect(c.destination)
                o.start(t); o.stop(t + d + 0.02)
            }
            t += d
        }
    }
}
