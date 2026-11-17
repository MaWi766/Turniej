package pl.mawi.TeleTurniej.domain

import pl.mawi.TeleTurniej.data.Match
import pl.mawi.TeleTurniej.data.Team
import pl.mawi.TeleTurniej.data.Tournament

object RoundRobin {
    const val DEFAULT_STEP_MIN = 60   // odstęp między meczami, gdy turniej nie ma określonego czasu meczu

    fun generate(
        tournament: Tournament, teams: List<Team>, existing: List<Match>,
        field: String = "Boisko 1"
    ): List<Match> {
        val firstSlot = tournament.date + 10 * 3_600_000L   // pierwszy mecz o 10:00 w dniu turnieju
        val stepMs = (tournament.matchDurationMin ?: DEFAULT_STEP_MIN) * 60_000L
        val sorted = teams.sortedBy { it.id }
        val result = mutableListOf<Match>()
        val all = existing.toMutableList()

        for (i in sorted.indices) {
            for (j in i + 1 until sorted.size) {
                val a = sorted[i]
                val b = sorted[j]
                val exists = existing.any {
                    (it.homeTeamId == a.id && it.awayTeamId == b.id) ||
                            (it.homeTeamId == b.id && it.awayTeamId == a.id)
                }
                if (exists) continue

                var m = Match(
                    tournamentId = tournament.id, homeTeamId = a.id,
                    awayTeamId = b.id, startTime = firstSlot, field = field
                )
                // Dopóki boisko jest zajęte, przesuwaj mecz o jeden odstęp.
                while (Rules.hasFieldConflict(m, all, tournament.matchDurationMin)) {
                    m = m.copy(startTime = m.startTime + stepMs)
                }
                result += m
                all += m
            }
        }
        return result
    }
}