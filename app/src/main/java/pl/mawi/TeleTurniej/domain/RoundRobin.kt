package pl.mawi.TeleTurniej.domain

import pl.mawi.TeleTurniej.data.Match
import pl.mawi.TeleTurniej.data.Team
import pl.mawi.TeleTurniej.data.Tournament

object RoundRobin {
    // Tworzy mecze dla wszystkich par, których jeszcze nie ma. Nic nie zapisuje do bazy.
    fun generate(tournament: Tournament, teams: List<Team>, existing: List<Match>,
                 field: String = "Boisko 1"): List<Match> {
        val firstSlot = tournament.date + 10 * 3_600_000L    // pierwszy mecz o 10:00 w dniu turnieju
        val sorted = teams.sortedBy { it.id }
        val result = mutableListOf<Match>()                  // zmienna lista (jak tablica w JS)
        val all = existing.toMutableList()                   // wszystko, z czym sprawdzamy konflikty

        for (i in sorted.indices) {
            for (j in i + 1 until sorted.size) {             // każda para tylko raz (i < j)
                val a = sorted[i]; val b = sorted[j]
                val exists = existing.any {
                    (it.homeTeamId == a.id && it.awayTeamId == b.id) ||
                            (it.homeTeamId == b.id && it.awayTeamId == a.id)
                }
                if (exists) continue

                var m = Match(tournamentId = tournament.id, homeTeamId = a.id,
                    awayTeamId = b.id, startTime = firstSlot, field = field)
                // Przesuwaj termin o długość meczu, dopóki boisko jest zajęte.
                while (Rules.hasFieldConflict(m, all)) {
                    m = m.copy(startTime = m.startTime + Rules.MATCH_DURATION_MS)
                }
                result += m; all += m
            }
        }
        return result
    }
}