package pl.mawi.TeleTurniej.data

import android.database.sqlite.SQLiteConstraintException
import pl.mawi.TeleTurniej.domain.RoundRobin
import pl.mawi.TeleTurniej.domain.Rules

// Funkcje zapisu zwracają String? : null = sukces, tekst = komunikat błędu dla użytkownika.
class Repository(private val db: AppDatabase) {

    fun observeTournament() = db.tournamentDao().observeCurrent()
    fun observeTeams(tournamentId: Long) = db.teamDao().observeByTournament(tournamentId)
    fun observeMatches(tournamentId: Long) = db.matchDao().observeByTournament(tournamentId)

    suspend fun saveTournament(current: Tournament?, name: String, discipline: String, date: Long,
                               win: Int?, draw: Int?, loss: Int?): String? {
        Rules.validateTournament(name, discipline, win, draw, loss)?.let { return it }
        // "?.let { return it }" znaczy: jeśli jest błąd, natychmiast go zwróć i zakończ funkcję.
        val t = Tournament(
            id = current?.id ?: 0,                  // edycja zachowuje ID, nowy dostaje 0 → baza nada
            name = name.trim(), discipline = discipline.trim(), date = date,
            pointsForWin = win!!, pointsForDraw = draw!!, pointsForLoss = loss!!  // "!!": walidacja już sprawdziła, że nie ma null
        )
        if (current == null) db.tournamentDao().insert(t) else db.tournamentDao().update(t)
        return null
    }

    suspend fun addTeam(tournamentId: Long, name: String): String? {
        val existing = db.teamDao().getByTournament(tournamentId)
        Rules.validateTeamName(name, existing)?.let { return it }
        return try {
            db.teamDao().insert(Team(tournamentId = tournamentId, name = name.trim())); null
        } catch (e: SQLiteConstraintException) {
            "Nie udało się zapisać drużyny (konflikt danych)."   // druga linia obrony: baza też pilnuje
        }
    }

    suspend fun deleteTeam(team: Team) = db.teamDao().delete(team)   // CASCADE usuwa też jej mecze

    suspend fun saveMatch(match: Match): String? {
        val clean = match.copy(field = match.field.trim())
        val teamIds = db.teamDao().getByTournament(clean.tournamentId).map { it.id }.toSet()
        val others = db.matchDao().getByTournament(clean.tournamentId)
            .filter { it.id != clean.id }          // przy edycji nie porównuj meczu z samym sobą
        Rules.validateMatch(clean, teamIds, others)?.let { return it }
        return try {
            if (clean.id == 0L) db.matchDao().insert(clean) else db.matchDao().update(clean)
            null
        } catch (e: SQLiteConstraintException) {
            "Nie udało się zapisać meczu (konflikt danych)."
        }
    }

    suspend fun deleteMatch(match: Match) = db.matchDao().delete(match)

    suspend fun generateRoundRobin(t: Tournament): String? {
        val teams = db.teamDao().getByTournament(t.id)
        if (teams.size < 2) return "Dodaj co najmniej dwie drużyny."
        val generated = RoundRobin.generate(t, teams, db.matchDao().getByTournament(t.id))
        if (generated.isEmpty()) return "Każda para drużyn ma już swój mecz."
        db.matchDao().insertAll(generated)
        return null
    }
}