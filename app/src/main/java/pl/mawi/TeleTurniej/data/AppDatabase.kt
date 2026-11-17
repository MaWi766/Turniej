package pl.mawi.TeleTurniej.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Tournament::class, Team::class, Match::class],  // lista tabel
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tournamentDao(): TournamentDao   // Room dopisze ciało tych funkcji
    abstract fun teamDao(): TeamDao
    abstract fun matchDao(): MatchDao

    companion object {   // "statyczna" część klasy
        @Volatile private var instance: AppDatabase? = null  // jedyny egzemplarz, na starcie brak

        // Zwraca bazę. Jeśli jeszcze nie istnieje, tworzy ją (tylko jeden wątek naraz).
        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,   // kontekst całej aplikacji, a nie ekranu
                    AppDatabase::class.java,
                    "tournament.db"               // plik w prywatnym katalogu: przetrwa restart
                ).build().also { instance = it }
            }
    }
}