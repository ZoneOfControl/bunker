package ua.bunker.game

/**
 * Хто з гравців на зв'язку.
 *
 * Кожен пристрій у кімнаті раз на [BEAT_MS] записує в `seen/<свій id>` час сервера Firebase.
 * Годинники на телефонах можуть розходитися, тому чужий час ми не порівнюємо зі своїм:
 * пам'ятаємо лише, коли (за своїм годинником) востаннє бачили, що позначка гравця змінилась.
 * Гравці старих версій позначок не ставлять — їх завжди вважаємо «на зв'язку».
 */
class Presence {
    private val lastValue = mutableMapOf<String, Long>()
    private val lastChange = mutableMapOf<String, Long>()
    private var lastObserve = 0L

    /** Викликати після кожного успішного читання кімнати. */
    fun observe(seen: Map<String, Long>, now: Long) {
        // Ми самі були без зв'язку або застосунок спав: чужим позначкам не можна вірити — рахуємо заново
        if (lastObserve != 0L && now - lastObserve > GAP_MS) lastChange.keys.forEach { lastChange[it] = now }
        lastObserve = now
        for ((id, v) in seen) if (lastValue[id] != v) { lastValue[id] = v; lastChange[id] = now }
    }

    fun reset() { lastValue.clear(); lastChange.clear(); lastObserve = 0L }

    /** Гравець [id] давно не виходив на зв'язок. */
    fun isAway(id: String, now: Long, after: Long = AWAY_MS): Boolean =
        lastChange[id]?.let { now - it > after } ?: false

    /** Чи має гравець [myId] забрати роль ведучого, бо ведучий давно мовчить і партія стоїть. */
    fun shouldTakeHost(room: Room, myId: String, now: Long): Boolean {
        val host = room.host
        if (host == myId || host !in room.seen) return false
        if (!isAway(host, now, HOST_AWAY_MS)) return false
        // Наступний за порядком входу гравець, який на зв'язку і сам ставить позначки
        val next = room.humans.firstOrNull { it.id != host && it.id in room.seen && !isAway(it.id, now) }
        return next?.id == myId
    }

    companion object {
        /** Як часто пристрій відзначається. */
        const val BEAT_MS = 10_000L
        /** Після скількох секунд тиші гравця позначаємо «без зв'язку». */
        const val AWAY_MS = 30_000L
        /** Після скількох секунд тиші ведучого роль переходить до іншого. */
        const val HOST_AWAY_MS = 45_000L
        /** Перерва між читаннями, після якої вважаємо, що без зв'язку були ми самі. */
        const val GAP_MS = 6_000L

        /** Значення, замість якого Firebase запише свій поточний час. */
        val SERVER_TIME: Map<String, Any?> = mapOf(".sv" to "timestamp")
    }
}
