package pl.mawi.TeleTurniej.domain

import pl.mawi.TeleTurniej.data.Match
import pl.mawi.TeleTurniej.data.MatchStatus
import pl.mawi.TeleTurniej.data.Team

// Jeden wiersz tabeli. "difference" jest liczone na żądanie (nie trzeba go przechowywać).
data class StandingRow(
    val team: Team,
    val played: Int, val won: Int, val drawn: Int, val lost: Int,
    val scored: Int,      // zdobyte (punkty/gole/sety: zależnie od dyscypliny)
    val conceded: Int,    // stracone
    val points: Int
) {
    val difference: Int get() = scored - conceded
}

object StandingsCalculator {

    // Pomocnicze "liczydło" jednej drużyny, dostępne tylko w tym pliku (private).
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
        val acc = teams.associate { it.id to Acc() }   // słownik: id drużyny → liczydło

        for (m in matches) {
            if (m.status != MatchStatus.PLAYED) continue    // liczą się tylko rozegrane
            val hs = m.homeScore ?: continue                // brak wyniku → pomiń mecz
            val aws = m.awayScore ?: continue
            val home = acc[m.homeTeamId] ?: continue
            val away = acc[m.awayTeamId] ?: continue
            home.add(hs, aws, pWin, pDraw, pLoss)           // gospodarz: zdobył hs, stracił aws
            away.add(aws, hs, pWin, pDraw, pLoss)           // gość: odwrotnie
        }

        return teams.map { t ->
            val a = acc.getValue(t.id)
            StandingRow(t, a.played, a.won, a.drawn, a.lost, a.scored, a.conceded, a.points)
        }.sortedWith(
            // KOLEJNOŚĆ (deterministyczna, zapisz w dokumentacji):
            compareByDescending<StandingRow> { it.points }          // 1. punkty
                .thenByDescending { it.difference }                  // 2. różnica
                .thenByDescending { it.scored }                      // 3. zdobyte
                .thenBy { it.team.name.lowercase() }                 // 4. nazwa A-Z
                .thenBy { it.team.id }                               // 5. ID (ostateczne rozstrzygnięcie)
        )
    }
}