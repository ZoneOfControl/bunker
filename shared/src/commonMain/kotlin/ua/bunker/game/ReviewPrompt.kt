package ua.bunker.game

/** Коли просити оцінку в Google Play: після 2-ї дограної партії і не частіше ніж раз на 30 днів. */
object ReviewPrompt {
    const val KEY_FINISHED = "gamesFinished"
    const val KEY_ASKED = "reviewAskedAt"
    const val MIN_GAMES = 2
    const val PAUSE_MS = 30L * 24 * 60 * 60 * 1000

    fun shouldAsk(finishedGames: Int, lastAskedMs: Long?, now: Long): Boolean =
        finishedGames >= MIN_GAMES && (lastAskedMs == null || now - lastAskedMs >= PAUSE_MS)
}
