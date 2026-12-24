package ua.bunker.game

/** Навчання для нових гравців: короткі кроки, які можна пропустити. */
object Tutorial {
    const val KEY = "tutorial"
    const val SHOW = "show"
    const val DONE = "done"

    enum class Step { GOAL, ROOM, CARDS, VOTE, FINAL }

    /**
     * Стан навчання при старті. Уперше показуємо лише тому, хто ще не вводив ім'я:
     * давні гравці після оновлення навчання не бачать (воно є в налаштуваннях).
     */
    fun initial(saved: String?, savedName: String?): String = saved ?: if (savedName == null) SHOW else DONE

    fun title(s: Step): String = when (s) {
        Step.GOAL -> tr("Not everyone will fit", "Місць на всіх не вистачить", "Мест на всех не хватит", "Der Platz reicht nicht für alle", "No hay sitio para todos", "Non c'è posto per tutti", "Não há lugar para todos")
        Step.ROOM -> tr("Gather your friends", "Збери друзів", "Собери друзей", "Hol deine Freunde dazu", "Reúne a tus amigos", "Riunisci gli amici", "Reúna os amigos")
        Step.CARDS -> tr("Your secret cards", "Твої таємні картки", "Твои тайные карты", "Deine geheimen Karten", "Tus cartas secretas", "Le tue carte segrete", "Suas cartas secretas")
        Step.VOTE -> tr("Discuss and vote", "Обговорюйте й голосуйте", "Обсуждайте и голосуйте", "Diskutiert und stimmt ab", "Debatid y votad", "Discutete e votate", "Discutam e votem")
        Step.FINAL -> tr("Hold out until the final", "Протримайся до фіналу", "Продержись до финала", "Halte bis zum Finale durch", "Aguanta hasta el final", "Resisti fino alla finale", "Aguente até a final")
    }

    fun text(s: Step): String = when (s) {
        Step.GOAL -> tr(
            "A catastrophe has happened, and the shelter only has room for half of the characters. Convince the others that it needs you.",
            "Сталася катастрофа, а в укритті є місце лише для половини персонажів. Переконай інших, що там потрібен саме ти.",
            "Случилась катастрофа, а в убежище есть место только для половины персонажей. Убеди остальных, что там нужен именно ты.",
            "Eine Katastrophe ist passiert, und im Schutzraum ist nur für die Hälfte der Figuren Platz. Überzeuge die anderen, dass er dich braucht.",
            "Ha ocurrido una catástrofe y en el refugio solo cabe la mitad de los personajes. Convence a los demás de que te necesita.",
            "È avvenuta una catastrofe e nel rifugio c'è posto solo per metà dei personaggi. Convinci gli altri che c'è bisogno di te.",
            "Aconteceu uma catástrofe, e no abrigo só cabe metade dos personagens. Convença os outros de que ele precisa de você.")
        Step.ROOM -> tr(
            "Create a room and send its code to your friends, or enter a code you were given. 2 to 16 people can play. Talk out loud: at one table or on a call.",
            "Створи кімнату й надішли друзям її код або введи код, який дали тобі. Грати можуть від 2 до 16 людей. Спілкуйтеся голосом: за одним столом або в дзвінку.",
            "Создай комнату и отправь друзьям её код или введи код, который дали тебе. Играть могут от 2 до 16 человек. Общайтесь голосом: за одним столом или в звонке.",
            "Erstelle einen Raum und schicke den Code an deine Freunde, oder gib einen Code ein, den du bekommen hast. 2 bis 16 Personen können spielen. Sprecht miteinander: an einem Tisch oder per Anruf.",
            "Crea una sala y envía el código a tus amigos, o escribe el código que te hayan dado. Pueden jugar de 2 a 16 personas. Hablad en voz alta: en la misma mesa o por llamada.",
            "Crea una stanza e manda il codice agli amici, oppure inserisci il codice che ti hanno dato. Si gioca da 2 a 16 persone. Parlate a voce: allo stesso tavolo o in chiamata.",
            "Crie uma sala e mande o código para os amigos, ou digite o código que você recebeu. Podem jogar de 2 a 16 pessoas. Conversem em voz alta: na mesma mesa ou em chamada.")
        Step.CARDS -> tr(
            "Profession, health, hobby, baggage… Only you can see your cards. Each round you reveal one of them to everyone.",
            "Професія, здоров'я, хобі, багаж… Свої картки бачиш лише ти. Щораунду одну з них ти відкриваєш усім.",
            "Профессия, здоровье, хобби, багаж… Свои карты видишь только ты. Каждый раунд одну из них ты открываешь всем.",
            "Beruf, Gesundheit, Hobby, Gepäck… Nur du siehst deine Karten. Jede Runde deckst du eine davon für alle auf.",
            "Profesión, salud, afición, equipaje… Solo tú ves tus cartas. Cada ronda revelas una de ellas a todos.",
            "Professione, salute, hobby, bagaglio… Solo tu vedi le tue carte. A ogni round ne scopri una a tutti.",
            "Profissão, saúde, hobby, bagagem… Só você vê as suas cartas. A cada rodada você revela uma delas a todos.")
        Step.VOTE -> tr(
            "Explain why the shelter needs you and who it can do without. Then everyone votes, and whoever gets the most votes is exiled.",
            "Поясни, чому ти потрібен в укритті, а без кого там обійдуться. Потім усі голосують, і хто набрав найбільше голосів, стає вигнанцем.",
            "Объясни, почему ты нужен в убежище, а без кого там обойдутся. Потом все голосуют, и кто набрал больше всего голосов, становится изгнанником.",
            "Erkläre, warum der Schutzraum dich braucht und auf wen er verzichten kann. Dann stimmen alle ab, und wer die meisten Stimmen bekommt, wird verbannt.",
            "Explica por qué el refugio te necesita y de quién puede prescindir. Después votan todos, y quien reciba más votos queda desterrado.",
            "Spiega perché il rifugio ha bisogno di te e di chi può fare a meno. Poi votano tutti e chi riceve più voti viene esiliato.",
            "Explique por que o abrigo precisa de você e quem ele pode dispensar. Depois todos votam, e quem receber mais votos é exilado.")
        Step.FINAL -> tr(
            "Whoever remains after 5 rounds gets into the shelter. The red special condition card can turn the game around: play it at any time, even after exile. Exiles keep voting too.",
            "Хто лишився після 5 раундів, потрапляє в укриття. Червона картка «Особливі умови» може перевернути гру: її можна зіграти будь-коли, навіть після вигнання. Вигнанці теж голосують далі.",
            "Кто остался после 5 раундов, попадает в убежище. Красная карта «Особые условия» может перевернуть игру: её можно сыграть когда угодно, даже после изгнания. Изгнанники тоже голосуют дальше.",
            "Wer nach 5 Runden übrig ist, kommt in den Schutzraum. Die rote Karte „Sonderbedingungen“ kann das Spiel drehen: Du kannst sie jederzeit spielen, sogar nach der Verbannung. Auch Verbannte stimmen weiter ab.",
            "Quien quede tras 5 rondas entra en el refugio. La carta roja de condición especial puede dar la vuelta a la partida: juégala cuando quieras, incluso tras el destierro. Los desterrados también siguen votando.",
            "Chi resta dopo 5 round entra nel rifugio. La carta rossa della condizione speciale può ribaltare la partita: si gioca in qualsiasi momento, anche dopo l'esilio. Anche gli esiliati continuano a votare.",
            "Quem sobrar depois de 5 rodadas entra no abrigo. A carta vermelha de condição especial pode virar o jogo: use-a a qualquer momento, até depois do exílio. Os exilados também continuam votando.")
    }

    /** Завдання на кроках, де можна спробувати самому; [done] — вже зроблено. */
    fun task(s: Step, done: Boolean): String? = when (s) {
        Step.CARDS -> if (!done) tr("Try it: swipe the card up", "Спробуй: свайпни картку вгору", "Попробуй: свайпни карту вверх", "Probier es: Wische die Karte nach oben", "Pruébalo: desliza la carta hacia arriba", "Prova: scorri la carta in alto", "Experimente: deslize a carta para cima")
            else tr("Done! Now everyone can see this card", "Готово! Тепер цю картку бачать усі", "Готово! Теперь эту карту видят все", "Fertig! Jetzt sehen alle diese Karte", "¡Listo! Ahora todos ven esta carta", "Fatto! Ora tutti vedono questa carta", "Pronto! Agora todos veem esta carta")
        Step.VOTE -> if (!done) tr("Try it: tap the button under a player", "Спробуй: натисни кнопку під гравцем", "Попробуй: нажми кнопку под игроком", "Probier es: Tippe auf den Knopf unter einem Spieler", "Pruébalo: toca el botón debajo de un jugador", "Prova: tocca il pulsante sotto un giocatore", "Experimente: toque no botão embaixo de um jogador")
            else tr("Your vote is in. You can change it until everyone has voted", "Голос зараховано. Його можна змінити, поки не проголосували всі", "Голос засчитан. Его можно изменить, пока не проголосовали все", "Deine Stimme zählt. Du kannst sie ändern, bis alle abgestimmt haben", "Voto registrado. Puedes cambiarlo hasta que todos hayan votado", "Voto registrato. Puoi cambiarlo finché non hanno votato tutti", "Voto registrado. Dá para mudar até todos votarem")
        else -> null
    }
}

/** Підказки під час гри: кожна з'являється у свій момент, поки гравець не натисне «Зрозуміло». */
object Tips {
    const val KEY_ON = "tips"
    const val KEY_SEEN = "tipsSeen"

    const val LOBBY = "lobby"
    const val REVEAL = "reveal"
    const val DISCUSS = "discuss"
    const val VOTE = "vote"
    const val SPECIAL_CARD = "special"
    const val EXILED = "exiled"

    /** Яку підказку показати гравцеві [myId] зараз, або null. */
    fun current(room: Room, myId: String, seen: Set<String>): String? {
        if (room.status == "lobby") return LOBBY.takeIf { it !in seen }
        val g = room.game?.takeIf { room.status == "game" } ?: return null
        val mine = room.charsOf(myId)
        if (mine.isEmpty()) return null
        val fit = buildList {
            if (mine.any { !it.alive }) add(EXILED)
            when (g.phase) {
                "reveal" -> if (mine.any { Logic.mustReveal(it, g) }) add(REVEAL)
                "discuss" -> {
                    add(DISCUSS)
                    // не все одразу: про особливу умову — з 2-го раунду
                    if (g.round >= 2 && mine.any { Specials.card(it.special) != null && !it.specialUsed }) add(SPECIAL_CARD)
                }
                "vote" -> add(VOTE)
            }
        }
        return fit.firstOrNull { it !in seen }
    }

    /** [classic] — класичний екран гри, де картка відкривається кнопкою, а не свайпом. */
    fun text(id: String, classic: Boolean = false): String = when (id) {
        LOBBY -> tr(
            "Tap «Invite friends» to send the room code. When everyone is here, the room creator starts the game.",
            "Натисни «Запросити друзів», щоб надіслати код кімнати. Коли всі зберуться, гру починає творець кімнати.",
            "Нажми «Пригласить друзей», чтобы отправить код комнаты. Когда все соберутся, игру начинает создатель комнаты.",
            "Tippe auf „Freunde einladen“, um den Raumcode zu senden. Wenn alle da sind, startet der Raumersteller das Spiel.",
            "Pulsa «Invitar a amigos» para enviar el código. Cuando estéis todos, el creador de la sala empieza la partida.",
            "Tocca «Invita gli amici» per mandare il codice. Quando ci siete tutti, chi ha creato la stanza avvia la partita.",
            "Toque em «Convidar amigos» para enviar o código. Quando todos chegarem, o criador da sala começa o jogo.")
        REVEAL -> if (classic) tr(
            "Find your card below and tap «Reveal». Until then only you can see it.",
            "Знайди нижче свою картку й натисни «Відкрити». До того її бачиш лише ти.",
            "Найди ниже свою карту и нажми «Открыть». До этого её видишь только ты.",
            "Suche unten deine Karte und tippe auf „Aufdecken“. Bis dahin siehst nur du sie.",
            "Busca tu carta más abajo y pulsa «Revelar». Hasta entonces solo la ves tú.",
            "Trova la tua carta più in basso e tocca «Scopri». Fino ad allora la vedi solo tu.",
            "Encontre sua carta abaixo e toque em «Revelar». Até lá só você a vê.")
        else tr(
            "Swipe a card up and everyone will see it. Sideways — browse your other cards; only you can see them.",
            "Свайпни картку вгору, і її побачать усі. Вбік — погортати інші свої картки, їх бачиш лише ти.",
            "Свайпни карту вверх, и её увидят все. Вбок — полистать другие свои карты, их видишь только ты.",
            "Wische eine Karte nach oben, dann sehen sie alle. Seitlich blätterst du durch deine anderen Karten, die nur du siehst.",
            "Desliza una carta hacia arriba y la verán todos. Hacia los lados ves tus otras cartas, que solo ves tú.",
            "Scorri una carta in alto e la vedranno tutti. Di lato sfogli le altre tue carte, che vedi solo tu.",
            "Deslize uma carta para cima e todos vão vê-la. Para os lados você vê suas outras cartas, que só você vê.")
        DISCUSS -> if (classic) tr(
            "Compare the revealed cards of the players below. Finished talking? Tap «Ready».",
            "Порівняй відкриті картки гравців нижче. Договорили? Натисни «Готовий».",
            "Сравни открытые карты игроков ниже. Договорили? Нажми «Готов».",
            "Vergleiche unten die aufgedeckten Karten der Spieler. Fertig geredet? Tippe auf „Bereit“.",
            "Compara las cartas reveladas de los jugadores más abajo. ¿Habéis terminado de hablar? Pulsa «Listo».",
            "Confronta le carte scoperte dei giocatori più in basso. Finito di parlare? Tocca «Pronto».",
            "Compare as cartas reveladas dos jogadores abaixo. Terminaram de conversar? Toque em «Pronto».")
        else tr(
            "Tap a player to see everything they have revealed. Finished talking? Tap «Ready».",
            "Натисни на гравця, щоб побачити все, що він відкрив. Договорили? Натисни «Готовий».",
            "Нажми на игрока, чтобы увидеть всё, что он открыл. Договорили? Нажми «Готов».",
            "Tippe auf einen Spieler, um alles zu sehen, was er aufgedeckt hat. Fertig geredet? Tippe auf „Bereit“.",
            "Toca a un jugador para ver todo lo que ha revelado. ¿Habéis terminado de hablar? Pulsa «Listo».",
            "Tocca un giocatore per vedere tutto ciò che ha scoperto. Finito di parlare? Tocca «Pronto».",
            "Toque em um jogador para ver tudo o que ele revelou. Terminaram de conversar? Toque em «Pronto».")
        VOTE -> tr(
            "The vote button is right on the player's card. You can change your vote until everyone has voted.",
            "Кнопка голосу — просто на картці гравця. Голос можна змінити, поки не проголосували всі.",
            "Кнопка голоса — прямо на карточке игрока. Голос можно изменить, пока не проголосовали все.",
            "Der Abstimmungsknopf ist direkt auf der Karte des Spielers. Du kannst deine Stimme ändern, bis alle abgestimmt haben.",
            "El botón de voto está en la propia ficha del jugador. Puedes cambiar el voto hasta que todos hayan votado.",
            "Il pulsante di voto è proprio sulla scheda del giocatore. Puoi cambiare il voto finché non hanno votato tutti.",
            "O botão de voto fica na própria ficha do jogador. Dá para mudar o voto até todos votarem.")
        SPECIAL_CARD -> tr(
            "You have a special condition card, the red one among your cards. You can play it at any time, once per game.",
            "У тебе є «Особлива умова» — червона картка серед твоїх. Її можна зіграти будь-коли, один раз за гру.",
            "У тебя есть «Особое условие» — красная карта среди твоих. Её можно сыграть когда угодно, один раз за игру.",
            "Du hast eine Sonderbedingung, die rote unter deinen Karten. Du kannst sie jederzeit spielen, einmal pro Spiel.",
            "Tienes una condición especial, la carta roja entre las tuyas. Puedes jugarla cuando quieras, una vez por partida.",
            "Hai una condizione speciale, la carta rossa tra le tue. Puoi giocarla in qualsiasi momento, una volta a partita.",
            "Você tem uma condição especial, a carta vermelha entre as suas. Pode jogá-la a qualquer momento, uma vez por jogo.")
        EXILED -> tr(
            "Exile isn't the end: you still discuss and vote with everyone, and can play your special condition.",
            "Вигнання — ще не кінець: ти й далі обговорюєш і голосуєш з усіма та можеш зіграти особливу умову.",
            "Изгнание — ещё не конец: ты и дальше обсуждаешь и голосуешь со всеми и можешь сыграть особое условие.",
            "Die Verbannung ist nicht das Ende: Du diskutierst und stimmst weiter mit ab und kannst deine Sonderbedingung spielen.",
            "El destierro no es el final: sigues debatiendo y votando con todos, y puedes jugar tu condición especial.",
            "L'esilio non è la fine: continui a discutere e votare con tutti e puoi giocare la tua condizione speciale.",
            "O exílio não é o fim: você continua discutindo e votando com todos e pode jogar sua condição especial.")
        else -> ""
    }
}
