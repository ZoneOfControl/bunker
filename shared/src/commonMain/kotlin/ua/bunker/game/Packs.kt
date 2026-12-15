package ua.bunker.game

/**
 * Платні набори карток («розширення») — лише власний вміст розробника, не з коробки видавця.
 *
 * Як це працює в грі:
 * - Купує розширення один гравець (Google Play, Android). Коли він створює кімнату, у налаштуваннях
 *   кімнати (opts/packs у Firebase) записуються id його розширень.
 * - Під час роздачі картки розширень просто додаються до звичайних колод цих категорій
 *   (див. [Cards.deal]). Грають з ними всі гравці кімнати, зокрема на Mac і в браузері.
 * - Тексти розширень є в кожній версії гри (вони потрібні, щоб показати картку будь-кому в кімнаті),
 *   платним є лише право створити кімнату з розширенням.
 *
 * Код картки розширення: «~prof:ext1.3» — категорія та сама, що в базовій колоді, тому правила
 * й особливі умови працюють з нею так само. Стара версія гри покаже такий код як є.
 */
class PackCard(val en: String, val uk: String, val other: Map<Lang, String> = emptyMap()) {
    fun text(lang: Lang): String = when (lang) {
        Lang.UK -> uk
        Lang.EN -> en
        Lang.ELF -> Tengwar.write(en)
        else -> other[lang] ?: en
    }
}

class CardPack(
    /** Короткий id у кодах карток і в Firebase (лише латиниця й цифри, без крапок і ком). */
    val id: String,
    /** Id одноразового товару в Google Play Console (Монетизація → Товари → Одноразові товари). */
    val productId: String,
    val title: PackCard,
    val description: PackCard,
    /** Категорія ([PACK_CATEGORIES]) → картки. */
    val cards: Map<String, List<PackCard>>,
)

object Packs {
    /** Категорії, до яких розширення можуть додавати картки. */
    val PACK_CATEGORIES = setOf("prof", "hobby", "bag", "fact")

    // TODO: замінити заглушки власними картками перед випуском.
    val EXT1 = CardPack(
        id = "ext1",
        productId = "pack_ext1",
        title = PackCard("Expansion №1", "Розширення №1",
            mapOf(Lang.RU to "Расширение №1", Lang.DE to "Erweiterung Nr. 1", Lang.ES to "Expansión n.º 1", Lang.IT to "Espansione n. 1", Lang.PT to "Expansão nº 1")),
        description = PackCard(
            "New professions, hobbies, baggage and facts. Everyone in your room plays with them.",
            "Нові професії, хобі, багаж і факти. З ними грає вся твоя кімната.",
            mapOf(
                Lang.RU to "Новые профессии, хобби, багаж и факты. С ними играет вся твоя комната.",
                Lang.DE to "Neue Berufe, Hobbys, Gepäck und Fakten. Dein ganzer Raum spielt damit.",
                Lang.ES to "Nuevas profesiones, aficiones, equipaje y datos. Toda tu sala juega con ellos.",
                Lang.IT to "Nuove professioni, hobby, bagagli e fatti. Tutta la tua stanza ci gioca.",
                Lang.PT to "Novas profissões, hobbies, bagagens e fatos. Toda a sua sala joga com eles.",
            ),
        ),
        cards = mapOf(
            "prof" to listOf(
                PackCard("Placeholder profession 1", "Заглушка: професія 1"),
                PackCard("Placeholder profession 2", "Заглушка: професія 2"),
                PackCard("Placeholder profession 3", "Заглушка: професія 3"),
            ),
            "hobby" to listOf(
                PackCard("Placeholder hobby 1", "Заглушка: хобі 1"),
                PackCard("Placeholder hobby 2", "Заглушка: хобі 2"),
            ),
            "bag" to listOf(
                PackCard("Placeholder baggage 1", "Заглушка: багаж 1"),
                PackCard("Placeholder baggage 2", "Заглушка: багаж 2"),
            ),
            "fact" to listOf(
                PackCard("Placeholder fact 1", "Заглушка: факт 1"),
                PackCard("Placeholder fact 2", "Заглушка: факт 2"),
            ),
        ),
    )

    /** Усі розширення. Порядок і id не змінювати після випуску: від них залежать коди карток. */
    val all: List<CardPack> = listOf(EXT1)

    fun byId(id: String): CardPack? = all.firstOrNull { it.id == id }
    fun byProduct(productId: String): CardPack? = all.firstOrNull { it.productId == productId }

    /** Розширення кімнати з рядка «ext1,ext2» (невідомі id відкидаються). */
    fun parse(ids: String?): List<String> =
        ids.orEmpty().split(",").map { it.trim() }.filter { byId(it) != null }.distinct()

    fun code(pack: String, cat: String, i: Int) = "${Code.P}$cat:$pack.$i"

    /** Коди всіх карток категорії [cat] з розширень [packIds], у сталому порядку. */
    fun codes(packIds: List<String>, cat: String): List<String> =
        all.filter { it.id in packIds }.flatMap { p -> p.cards[cat].orEmpty().indices.map { code(p.id, cat, it) } }

    /** Те саме для всіх категорій: категорія → коди. Для [Cards.deal]. */
    fun extra(packIds: List<String>): Map<String, List<String>> =
        PACK_CATEGORIES.associateWith { codes(packIds, it) }.filterValues { it.isNotEmpty() }

    /** Текст картки розширення мовою [lang] або null, якщо це не картка розширення. */
    fun text(v: String?, lang: Lang): String? {
        if (v == null || !v.startsWith(Code.P)) return null
        val body = v.removePrefix(Code.P)
        val cat = body.substringBefore(':', "")
        val rest = body.substringAfter(':', "")
        if (cat.isEmpty() || '.' !in rest) return null
        val pack = byId(rest.substringBefore('.')) ?: return null
        val i = rest.substringAfter('.').toIntOrNull() ?: return null
        return pack.cards[cat]?.getOrNull(i)?.text(lang)
    }
}
