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
    private val min = 60_000L   // jedna minuta w milisekundach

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
        val after = table(listOf(played(1, 1, 2, 0, 3)))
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
        val a = table(emptyList(), teams).map { it.team.id }
        val b = table(emptyList(), teams.reversed()).map { it.team.id }
        assertEquals(listOf(1L, 2L, 3L, 4L), a)
        assertEquals(a, b)
    }

    @Test fun sameTeamIsRejected() {
        val m = played(1, 1, 1, 2, 0)
        assertNotNull(Rules.validateMatch(m, ids, emptyList(), null))
    }

    @Test fun negativeScoreIsRejected() {
        val m = played(1, 1, 2, -1, 0)
        assertEquals("Wynik nie może być ujemny.", Rules.validateMatch(m, ids, emptyList(), null))
    }

    @Test fun scoreForUnplayedMatchIsRejected() {
        val m = played(1, 1, 2, 1, 0).copy(status = MatchStatus.SCHEDULED)
        assertNotNull(Rules.validateMatch(m, ids, emptyList(), null))
    }

    @Test fun fieldConflictWithKnownDuration() {
        val existing = played(1, 1, 2, 0, 0).copy(startTime = 1_000_000L)
        val clash = played(2, 3, 4, 0, 0).copy(startTime = 1_000_000L + 30 * min)
        assertNotNull(Rules.validateMatch(clash, ids, listOf(existing), 90))   // 30 min < 90 → konflikt
        val free = clash.copy(startTime = 1_000_000L + 90 * min)
        assertNull(Rules.validateMatch(free, ids, listOf(existing), 90))       // równo 90 min → OK
    }

    @Test fun fieldConflictWithoutDurationOnlyAtSameStart() {
        val existing = played(1, 1, 2, 0, 0).copy(startTime = 1_000_000L)
        val sameStart = played(2, 3, 4, 0, 0).copy(startTime = 1_000_000L)
        assertNotNull(Rules.validateMatch(sameStart, ids, listOf(existing), null))
        val later = sameStart.copy(startTime = 1_000_000L + 30 * min)
        assertNull(Rules.validateMatch(later, ids, listOf(existing), null))
    }

    @Test fun tournamentDurationIsValidated() {
        assertNull(Rules.validateTournament("Puchar", "Siatkówka", 3, 1, 0, null))   // puste = OK
        assertNull(Rules.validateTournament("Puchar", "Hokej", 3, 1, 0, 60))
        assertNotNull(Rules.validateTournament("Puchar", "Hokej", 3, 1, 0, 0))       // 0 minut = błąd
        assertNotNull(Rules.validateTournament("Puchar", "Hokej", 3, 1, 0, -5))
    }
}