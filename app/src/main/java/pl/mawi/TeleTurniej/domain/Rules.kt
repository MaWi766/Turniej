package pl.mawi.TeleTurniej.domain

import pl.mawi.TeleTurniej.data.Match
import pl.mawi.TeleTurniej.data.MatchStatus
import pl.mawi.TeleTurniej.data.Team
import kotlin.math.abs

object Rules {
    const val MATCH_DURATION_MIN = 90                 // założenie: mecz trwa 90 min (zapisz w dokumentacji)
    const val MATCH_DURATION_MS = MATCH_DURATION_MIN * 60_000L  // to samo w milisekundach
    const val MAX_LENGTH = 40                         // limit długości nazw

    // Każda funkcja walidująca zwraca String? : tekst błędu albo null, gdy wszystko OK.

    fun validateTournament(name: String, discipline: String,
                           win: Int?, draw: Int?, loss: Int?): String? {
        val n = name.trim()          // trim() usuwa spacje z brzegów, jak w JS
        val d = discipline.trim()
        return when {                // sprawdzamy po kolei, pierwszy pasujący warunek wygrywa
            n.isEmpty() -> "Podaj nazwę turnieju."
            n.length > MAX_LENGTH -> "Nazwa turnieju może mieć maks. $MAX_LENGTH znaków."
            d.isEmpty() -> "Podaj dyscyplinę."
            d.length > MAX_LENGTH -> "Dyscyplina może mieć maks. $MAX_LENGTH znaków."
            win == null || draw == null || loss == null -> "Punktacja musi składać się z liczb całkowitych."
            win < 0 || draw < 0 || loss < 0 -> "Punkty za wynik nie mogą być ujemne."
            else -> null             // brak błędu
        }
    }

    fun validateTeamName(name: String, existing: List<Team>): String? {
        val n = name.trim()
        return when {
            n.isEmpty() -> "Podaj nazwę drużyny."
            n.length > MAX_LENGTH -> "Nazwa drużyny może mieć maks. $MAX_LENGTH znaków."
            existing.any { it.name.equals(n, ignoreCase = true) } ->
                "Drużyna o takiej nazwie już istnieje."
            else -> null
        }
    }

    // Czy dwa mecze na tym samym boisku nachodzą na siebie czasowo?
    // "others" to mecze do porównania. Wołający sam wyrzuca z nich edytowany mecz.
    fun hasFieldConflict(match: Match, others: List<Match>): Boolean =
        others.any { o ->
            o.field.trim().equals(match.field.trim(), ignoreCase = true) &&
                    abs(o.startTime - match.startTime) < MATCH_DURATION_MS
        }

    fun validateMatch(match: Match, teamIds: Set<Long>, others: List<Match>): String? {
        val hs = match.homeScore
        val aws = match.awayScore
        return when {
            // Ta reguła jest PIERWSZA, więc wynik dla "drużyny samej ze sobą" nigdy nie zostanie zapisany.
            match.homeTeamId == match.awayTeamId -> "Drużyna nie może grać sama ze sobą."
            match.homeTeamId !in teamIds || match.awayTeamId !in teamIds ->
                "Obie drużyny muszą należeć do tego turnieju."
            match.field.trim().isEmpty() -> "Podaj boisko."
            match.field.trim().length > MAX_LENGTH -> "Nazwa boiska może mieć maks. $MAX_LENGTH znaków."
            match.status == MatchStatus.SCHEDULED && (hs != null || aws != null) ->
                "Nie można zapisać wyniku dla meczu nierozegranego."
            match.status == MatchStatus.PLAYED && (hs == null || aws == null) ->
                "Mecz rozegrany wymaga wyniku obu drużyn."
            (hs ?: 0) < 0 || (aws ?: 0) < 0 -> "Wynik nie może być ujemny."
            hasFieldConflict(match, others) -> "Na tym boisku o tej porze jest już inny mecz."
            else -> null
        }
    }
}