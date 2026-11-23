package pl.mawi.TeleTurniej.ui

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// Pomocnik do dat. Daty w bazie to liczby (milisekundy), a człowiek chce zobaczyć "17.11.2026".
object Dates {
    private val locale = Locale("pl", "PL")

    fun day(millis: Long): String =
        SimpleDateFormat("dd.MM.yyyy", locale).format(Date(millis))

    fun dateTime(millis: Long): String =
        SimpleDateFormat("dd.MM.yyyy HH:mm", locale).format(Date(millis))

    // Dzisiejsza północ (czas lokalny) jako liczba.
    fun todayMidnight(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    // Kalendarz wyboru daty liczy w UTC, więc te dwie funkcje przeliczają między strefami,
    // żeby data nie przesunęła się o dzień.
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