package ua.bunker.game

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Видавець заборонив назву настільної гри, тож гравець не має бачити її жодною мовою.
 * Внутрішні імена (ua.bunker.game, BunkerApp, Need.BUNKER, g.bunkerCards, "bunker") дозволені: їх на екрані немає.
 */
class NameTest {
    private val banned = Regex("""\bBunker(?:s|n|karten?|plätze)?\b|(?<!Need\.)\bBUNKER\b(?! \})|(?i:бункер|búnker|bunkier)""")

    @Test fun playersNeverSeeTheOldName() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").isFile }
        val files = listOf("shared/src/commonMain", "app/src/main", "web/src/jsMain", "play/listing")
            .flatMap { File(root, it).walkTopDown().toList() }
            .filter { it.isFile && it.extension in setOf("kt", "xml", "txt", "html", "css", "webmanifest") }
        assertTrue(files.size > 40, "знайдено лише ${files.size} файлів")
        val found = files.flatMap { f ->
            f.readLines().mapIndexedNotNull { i, line -> banned.find(line)?.let { "${f.relativeTo(root)}:${i + 1}: ${it.value}" } }
        }
        assertEquals(emptyList(), found)
    }
}
