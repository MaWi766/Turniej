package pl.mawi.TeleTurniej.ui

import pl.mawi.TeleTurniej.data.Match

// Mecz razem z czytelnymi nazwami drużyn: tego potrzebuje lista w terminarzu.
data class MatchItem(
    val match: Match,
    val homeName: String,
    val awayName: String
)