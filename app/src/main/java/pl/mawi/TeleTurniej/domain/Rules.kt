package pl.mawi.TeleTurniej.domain

import pl.mawi.TeleTurniej.data.Match
import pl.mawi.TeleTurniej.data.MatchStatus
import pl.mawi.TeleTurniej.data.Team
import kotlin.math.abs

object Rules {
    const val MAX_LENGTH = 40            // maks. długość nazw
    const val MAX_DURATION_MIN = 1440    // maks. czas meczu: 24 godziny

    // Każda funkcja walidująca zwraca tekst błędu albo null (czyli "wszystko w porządku").

    fun validateTournament(
        name: String, discipline: String,
        win: Int?, draw: Int?, loss: Int?,
        durationMin: Int?                 // null = czas meczu nieokreślony
    ): String? {
        val n = name.trim()
        val d = discipline.trim()
        return when {
            n.isEmpty() -> "Podaj nazwę turnieju."
            n.length > MAX_LENGTH -> "Nazwa turnieju może mieć maks. $MAX_LENGTH znaków."
            d.isEmpty() -> "Podaj dyscyplinę."
            d.length > MAX_LENGTH -> "Dyscyplina może mieć maks. $MAX_LENGTH znaków."
            win == null || draw == null || loss == null ->
                "Punktacja musi składać się z liczb całkowitych."
            win < 0 || draw < 0 || loss < 0 -> "Punkty za wynik nie mogą być ujemne."
            durationMin != null && (durationMin < 1 || durationMin > MAX_DURATION_MIN) ->
                "Czas meczu to liczba minut od 1 do $MAX_DURATION_MIN (lub zostaw puste)."
            else -> null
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

    // Czy dwa mecze na tym samym boisku kolidują?
    // durationMin = czas meczu z ustawień turnieju (albo null, gdy go nie ma).
    fun hasFieldConflict(match: Match, others: List<Match>, durationMin: Int?): Boolean {
        val durationMs = durationMin?.let { it * 60_000L }   // minuty → milisekundy (albo null)
        return others.any { o ->
            val sameField = o.field.trim().equals(match.field.trim(), ignoreCase = true)
            if (!sameField) {
                false
            } else if (durationMs == null) {
                o.startTime == match.startTime               // brak czasu: konflikt tylko przy tym samym starcie
            } else {
                abs(o.startTime - match.startTime) < durationMs  // czas znany: sprawdzamy nachodzenie
            }
        }
    }

    fun validateMatch(
        match: Match, teamIds: Set<Long>, others: List<Match>, durationMin: Int?
    ): String? {
        val hs = match.homeScore
        val aws = match.awayScore
        return when {
            match.homeTeamId == match.awayTeamId -> "Drużyna nie może grać sama ze sobą."
            match.homeTeamId !in teamIds || match.awayTeamId !in teamIds ->
                "Obie drużyny muszą należeć do tego turnieju."
            match.field.trim().isEmpty() -> "Podaj boisko."
            match.field.trim().length > MAX_LENGTH ->
                "Nazwa boiska może mieć maks. $MAX_LENGTH znaków."
            match.status == MatchStatus.SCHEDULED && (hs != null || aws != null) ->
                "Nie można zapisać wyniku dla meczu nierozegranego."
            match.status == MatchStatus.PLAYED && (hs == null || aws == null) ->
                "Mecz rozegrany wymaga wyniku obu drużyn."
            (hs ?: 0) < 0 || (aws ?: 0) < 0 -> "Wynik nie może być ujemny."
            hasFieldConflict(match, others, durationMin) ->
                "Na tym boisku o tej porze jest już inny mecz."
            else -> null
        }
    }
}