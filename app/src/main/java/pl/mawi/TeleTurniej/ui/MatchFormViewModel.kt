package pl.mawi.TeleTurniej.ui

import androidx.lifecycle.ViewModel

// Pamięta wybory z list i pickerów w formularzu meczu.
// Dzięki temu po obrocie telefonu nic nie ginie.
class MatchFormViewModel : ViewModel() {
    var loaded = false      // czy formularz został już wypełniony (żeby nie nadpisywać po obrocie)
    var homeId: Long? = null
    var awayId: Long? = null
    var day: Long? = null   // północ wybranego dnia (czas lokalny)
    var hour = 10
    var minute = 0
}

