package pl.mawi.TeleTurniej.domain


import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import pl.mawi.TeleTurniej.data.Match
import pl.mawi.TeleTurniej.data.MatchStatus
import pl.mawi.TeleTurniej.data.Team

class DomainTest {
    private val teams = (1L..4L).map { Team(id = it, tournamentId = 1, name = "Drużyna $it") }
    private val ids = teams.map { it.id }.toSet()

    private fun played(id: Long, h: Long, a: Long, hs: Int, aws: Int) = Match(
        id = id, tournamentId = 1, homeTeamId = h, awayTeamId = a,
        startTime = id * 10_000_000L, field = "B1",
        status = MatchStatus.PLAYED, homeScore = hs, awayScore = aws
    )
    private fun table(ms: List<Match>, ts: List<Team> = teams) =
        StandingsCalculator.calculate(ts, ms, 3, 1, 0)

    @Test fun winGivesThreePoints() {
        val r = table(listOf(played(1, 1, 2, 2, 0)))
        assertEquals(3, r.first { it.team.id == 1L }.points)
        assertEquals(0, r.first { it.team.id == 2L }.points)
    }

    @Test fun correctingScoreRecalculatesTable() {
        val before = table(listOf(played(1, 1, 2, 2, 0)))
        val after = table(listOf(played(1, 1, 2, 0, 3)))      // ten sam mecz, poprawiony wynik
        assertEquals(3, before.first { it.team.id == 1L }.points)
        assertEquals(0, after.first { it.team.id == 1L }.points)
        assertEquals(3, after.first { it.team.id == 2L }.points)
    }

    @Test fun drawGivesOnePointEach() {
        val r = table(listOf(played(1, 1, 2, 1, 1)))
        assertEquals(1, r.first { it.team.id == 1L }.points)
        assertEquals(1, r.first { it.team.id == 2L }.points)
    }

    @Test fun equalPointsAreOrderedDeterministically() {
        // brak meczów → wszyscy mają 0 pkt, 0 różnicy → rozstrzyga nazwa
        val a = table(emptyList(), teams).map { it.team.id }
        val b = table(emptyList(), teams.reversed()).map { it.team.id }   // inne wejście
        assertEquals(listOf(1L, 2L, 3L, 4L), a)
        assertEquals(a, b)
    }

    @Test fun sameTeamIsRejected() {
        val m = played(1, 1, 1, 2, 0)
        assertNotNull(Rules.validateMatch(m, ids, emptyList()))
    }

    @Test fun negativeScoreIsRejected() {
        val m = played(1, 1, 2, -1, 0)
        assertEquals("Wynik nie może być ujemny.", Rules.validateMatch(m, ids, emptyList()))
    }

    @Test fun scoreForUnplayedMatchIsRejected() {
        val m = played(1, 1, 2, 1, 0).copy(status = MatchStatus.SCHEDULED)
        assertNotNull(Rules.validateMatch(m, ids, emptyList()))
    }

    @Test fun fieldConflictIsRejected() {
        val existing = played(1, 1, 2, 0, 0).copy(startTime = 1_000_000L)
        val clash = played(2, 3, 4, 0, 0).copy(startTime = 1_000_000L + 30 * 60_000L)  // 30 min później
        assertNotNull(Rules.validateMatch(clash, ids, listOf(existing)))
        val free = clash.copy(startTime = 1_000_000L + Rules.MATCH_DURATION_MS)         // dokładnie po meczu
        assertNull(Rules.validateMatch(free, ids, listOf(existing)))
    }
}