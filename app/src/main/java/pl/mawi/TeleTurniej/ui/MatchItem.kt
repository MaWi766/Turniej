package pl.mawi.TeleTurniej.ui

import pl.mawi.TeleTurniej.data.Match

data class MatchItem(
    val match: Match,
    val homeName: String,
    val awayName: String
)