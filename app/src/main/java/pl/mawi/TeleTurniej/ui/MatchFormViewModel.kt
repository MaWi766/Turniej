package pl.mawi.TeleTurniej.ui

import androidx.lifecycle.ViewModel


class MatchFormViewModel : ViewModel() {
    var loaded = false
    var homeId: Long? = null
    var awayId: Long? = null
    var day: Long? = null
    var hour = 10
    var minute = 0
}

