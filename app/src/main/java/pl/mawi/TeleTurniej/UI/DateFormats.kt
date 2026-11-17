package pl.mawi.TeleTurniej.UI

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// Pomocnik do dat. Daty w bazie to liczby (milisekundy), a człowiek chce zobaczyć "17.11.2026".
object DateFormats {
    private val pl = Locale("pl", "PL")

    // 1795000000000 → "17.11.2026"
    fun day(millis: Long): String = SimpleDateFormat("dd.MM.yyyy", pl).format(Date(millis))

    // → "17.11.2026 14:30" (użyjemy w terminarzu)
    fun dateTime(millis: Long): String = SimpleDateFormat("dd.MM.yyyy HH:mm", pl).format(Date(millis))

    // Dzisiejsza północ (czasu lokalnego) jako liczba.
    fun todayMidnight(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    // Kalendarz wyboru daty liczy w strefie UTC. Gdybyśmy zapisali jego wynik wprost,
    // data mogłaby się przesunąć o dzień. Dlatego te dwie funkcje przeliczają między strefami.
    fun localToUtcMidnight(localMillis: Long): Long {
        val local = Calendar.getInstance().apply { timeInMillis = localMillis }
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }

    fun utcToLocalMidnight(utcMillis: Long): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
        return Calendar.getInstance().apply {
            clear()
            set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }
}