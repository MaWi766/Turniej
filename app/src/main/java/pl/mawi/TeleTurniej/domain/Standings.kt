package pl.mawi.TeleTurniej.domain

import pl.mawi.TeleTurniej.data.Match
import pl.mawi.TeleTurniej.data.MatchStatus
import pl.mawi.TeleTurniej.data.Team


data class StandingRow(
    val team: Team,
    val played: Int, val won: Int, val drawn: Int, val lost: Int,
    val scored: Int,
    val conceded: Int,
    val points: Int
) {
    val difference: Int get() = scored - conceded
}

object StandingsCalculator {


    private class Acc {
        var played = 0; var won = 0; var drawn = 0; var lost = 0
        var scored = 0; var conceded = 0; var points = 0

        fun add(s: Int, c: Int, pWin: Int, pDraw: Int, pLoss: Int) {
            played++; scored += s; conceded += c
            when {
                s > c -> { won++; points += pWin }
                s == c -> { drawn++; points += pDraw }
                else -> { lost++; points += pLoss }
            }
        }
    }

    fun calculate(teams: List<Team>, matches: List<Match>,
                  pWin: Int, pDraw: Int, pLoss: Int): List<StandingRow> {
        val acc = teams.associate { it.id to Acc() }
        for (m in matches) {
            if (m.status != MatchStatus.PLAYED) continue
            val hs = m.homeScore ?: continue
            val aws = m.awayScore ?: continue
            val home = acc[m.homeTeamId] ?: continue
            val away = acc[m.awayTeamId] ?: continue
            home.add(hs, aws, pWin, pDraw, pLoss)
            away.add(aws, hs, pWin, pDraw, pLoss)
        }

        return teams.map { t ->
            val a = acc.getValue(t.id)
            StandingRow(t, a.played, a.won, a.drawn, a.lost, a.scored, a.conceded, a.points)
        }.sortedWith(

            compareByDescending<StandingRow> { it.points }
                .thenByDescending { it.difference }
                .thenByDescending { it.scored }
                .thenBy { it.team.name.lowercase() }
                .thenBy { it.team.id }
        )
    }
}