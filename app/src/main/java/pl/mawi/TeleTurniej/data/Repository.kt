package pl.mawi.TeleTurniej.data

import android.database.sqlite.SQLiteConstraintException
import pl.mawi.TeleTurniej.domain.RoundRobin
import pl.mawi.TeleTurniej.domain.Rules

// Funkcje zapisu zwracają null (sukces) albo tekst błędu dla użytkownika.
class Repository(private val db: AppDatabase) {

    fun observeTournament() = db.tournamentDao().observeCurrent()
    fun observeTeams(tournamentId: Long) = db.teamDao().observeByTournament(tournamentId)
    fun observeMatches(tournamentId: Long) = db.matchDao().observeByTournament(tournamentId)

    suspend fun saveTournament(
        current: Tournament?, name: String, discipline: String, date: Long,
        win: Int?, draw: Int?, loss: Int?, durationMin: Int?
    ): String? {
        Rules.validateTournament(name, discipline, win, draw, loss, durationMin)?.let { return it }
        val t = Tournament(
            id = current?.id ?: 0,
            name = name.trim(), discipline = discipline.trim(), date = date,
            pointsForWin = win!!, pointsForDraw = draw!!, pointsForLoss = loss!!,
            matchDurationMin = durationMin
        )
        if (current == null) db.tournamentDao().insert(t) else db.tournamentDao().update(t)
        return null
    }

    suspend fun addTeam(tournamentId: Long, name: String): String? {
        val existing = db.teamDao().getByTournament(tournamentId)
        Rules.validateTeamName(name, existing)?.let { return it }
        return try {
            db.teamDao().insert(Team(tournamentId = tournamentId, name = name.trim()))
            null
        } catch (e: SQLiteConstraintException) {
            "Nie udało się zapisać drużyny (konflikt danych)."
        }
    }

    suspend fun deleteTeam(team: Team) = db.teamDao().delete(team)

    suspend fun saveMatch(match: Match): String? {
        val clean = match.copy(field = match.field.trim())
        val tournament = db.tournamentDao().getById(clean.tournamentId)
            ?: return "Nie znaleziono turnieju."
        val teamIds = db.teamDao().getByTournament(clean.tournamentId).map { it.id }.toSet()
        val all = db.matchDao().getByTournament(clean.tournamentId)

        // Zapisana wcześniej wersja tego meczu (null, gdy mecz jest nowy).
        val previous = all.firstOrNull { it.id == clean.id }

        // Czy termin i boisko zostały takie same jak w zapisanym meczu?
        val slotUnchanged = previous != null &&
                previous.startTime == clean.startTime &&
                previous.field.trim().equals(clean.field, ignoreCase = true)

        // Gdy termin się nie zmienił, nie sprawdzamy konfliktów (pusta lista "innych meczów").
        // Gdy się zmienił, porównujemy z pozostałymi meczami (bez edytowanego).
        val others = if (slotUnchanged) emptyList() else all.filter { it.id != clean.id }

        Rules.validateMatch(clean, teamIds, others, tournament.matchDurationMin)?.let { return it }
        return try {
            if (clean.id == 0L) db.matchDao().insert(clean) else db.matchDao().update(clean)
            null
        } catch (e: SQLiteConstraintException) {
            "Nie udało się zapisać meczu (konflikt danych)."
        }
    }
    // Usuwa turniej razem z drużynami i meczami (CASCADE w bazie).
    suspend fun clearAll() = db.tournamentDao().clearAll()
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