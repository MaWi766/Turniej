package pl.mawi.TeleTurniej.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TournamentDao {
    @Query("DELETE FROM tournaments")
    suspend fun clearAll()
    @Insert suspend fun insert(tournament: Tournament): Long   // zwraca nadane ID
    @Update suspend fun update(tournament: Tournament)

    // Aplikacja obsługuje jeden turnieju: bierzemy pierwszy. Zwraca Flow (strumień),
    // więc ekran odświeży się sam po każdej zmianie w tabeli.
    @Query("SELECT * FROM tournaments ORDER BY id LIMIT 1")
    fun observeCurrent(): Flow<Tournament?>

    @Query("SELECT * FROM tournaments WHERE id = :id")
    suspend fun getById(id: Long): Tournament?
}

@Dao
interface TeamDao {
    @Insert suspend fun insert(team: Team): Long
    @Delete suspend fun delete(team: Team)

    @Query("SELECT * FROM teams WHERE tournamentId = :tournamentId ORDER BY name")
    fun observeByTournament(tournamentId: Long): Flow<List<Team>>   // do ekranu (na żywo)

    @Query("SELECT * FROM teams WHERE tournamentId = :tournamentId")
    suspend fun getByTournament(tournamentId: Long): List<Team>      // jednorazowy odczyt (do walidacji)
}

@Dao
interface MatchDao {
    @Insert suspend fun insert(match: Match): Long
    @Insert suspend fun insertAll(matches: List<Match>)   // Room robi to w jednej transakcji
    @Update suspend fun update(match: Match)
    @Delete suspend fun delete(match: Match)

    @Query("SELECT * FROM matches WHERE tournamentId = :tournamentId ORDER BY startTime, id")
    fun observeByTournament(tournamentId: Long): Flow<List<Match>>

    @Query("SELECT * FROM matches WHERE tournamentId = :tournamentId")
    suspend fun getByTournament(tournamentId: Long): List<Match>
}