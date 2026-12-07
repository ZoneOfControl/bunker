package ua.bunker.game

/**
 * Тексти колоди однією мовою. Списки йдуть у тому самому порядку, що й українські в [Cards]:
 * у Firebase зберігається лише номер картки, а текст кожен гравець бачить своєю мовою.
 */
class DeckText(
    val catastrophes: List<Pair<String, String>>,
    val bunkerFeatures: List<String>,
    val stayDurations: List<String>,
    val foodSupplies: List<String>,
    val professions: List<String>,
    val health: List<String>,
    val severities: List<String>,
    val hobbies: List<String>,
    val phobias: List<String>,
    val baggage: List<String>,
    val facts: List<String>,
    val roomAdjectives: List<String>,
    val roomNouns: List<String>,
    /** У романських мовах прикметник іде після іменника: «Erizos Dormilones». */
    val nounFirst: Boolean,
    /** id картки «Особливі умови» → (назва, опис). */
    val specials: Map<String, Pair<String, String>>,
) {
    companion object {
        val UK by lazy {
            DeckText(
                catastrophes = Cards.catastrophes.map { it.title to it.text },
                bunkerFeatures = Cards.bunkerFeatures,
                stayDurations = Cards.stayDurations,
                foodSupplies = Cards.foodSupplies,
                professions = Cards.professions,
                health = Cards.health,
                severities = Cards.severities,
                hobbies = Cards.hobbies,
                phobias = Cards.phobias,
                baggage = Cards.baggage,
                facts = Cards.facts,
                roomAdjectives = RoomNames.adjectives,
                roomNouns = RoomNames.nouns,
                nounFirst = false,
                specials = Specials.deck.associate { it.id to (it.ukTitle to it.ukText) },
            )
        }

        fun of(lang: Lang): DeckText = when (lang) {
            Lang.UK -> UK
            Lang.EN -> DeckEn.deck
            Lang.RU -> DeckRu.deck
            Lang.DE -> DeckDe.deck
            Lang.ES -> DeckEs.deck
            Lang.IT -> DeckIt.deck
            Lang.PT -> DeckPt.deck
            Lang.ELF -> ELF
        }

        /** Ельфійська колода — англійська, записана тенгваром. */
        val ELF by lazy {
            val e = DeckEn.deck
            fun List<String>.w() = map { Tengwar.write(it) }
            DeckText(
                catastrophes = e.catastrophes.map { Tengwar.write(it.first) to Tengwar.write(it.second) },
                bunkerFeatures = e.bunkerFeatures.w(), stayDurations = e.stayDurations.w(), foodSupplies = e.foodSupplies.w(),
                professions = e.professions.w(), health = e.health.w(), severities = e.severities.w(), hobbies = e.hobbies.w(),
                phobias = e.phobias.w(), baggage = e.baggage.w(), facts = e.facts.w(),
                roomAdjectives = e.roomAdjectives.w(), roomNouns = e.roomNouns.w(), nounFirst = false,
                specials = e.specials.mapValues { (_, v) -> Tengwar.write(v.first) to Tengwar.write(v.second) },
            )
        }

        val current: DeckText get() = of(I18n.lang)
    }
}
