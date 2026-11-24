package pl.mawi.TeleTurniej.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.mawi.TeleTurniej.data.AppDatabase
import pl.mawi.TeleTurniej.data.Match
import pl.mawi.TeleTurniej.data.Repository
import pl.mawi.TeleTurniej.data.Team
import pl.mawi.TeleTurniej.data.Tournament
import pl.mawi.TeleTurniej.domain.StandingRow
import pl.mawi.TeleTurniej.domain.StandingsCalculator

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = Repository(AppDatabase.get(app))

    val tournament: StateFlow<Tournament?> = repo.observeTournament()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val teams: StateFlow<List<Team>> = tournament
        .flatMapLatest { t -> if (t == null) flowOf(emptyList()) else repo.observeTeams(t.id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val matches: StateFlow<List<Match>> = tournament
        .flatMapLatest { t -> if (t == null) flowOf(emptyList()) else repo.observeMatches(t.id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Filtr terminarza: null = wszystkie drużyny, inaczej ID wybranej drużyny.
    val selectedTeamId = MutableStateFlow<Long?>(null)

    val matchItems: StateFlow<List<MatchItem>> =
        combine(teams, matches, selectedTeamId) { ts, ms, sel ->
            val names = ts.associate { it.id to it.name }
            ms.filter { sel == null || it.homeTeamId == sel || it.awayTeamId == sel }
                .map { MatchItem(it, names[it.homeTeamId] ?: "?", names[it.awayTeamId] ?: "?") }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val standings: StateFlow<List<StandingRow>> =
        combine(tournament, teams, matches) { t, ts, ms ->
            if (t == null) emptyList()
            else StandingsCalculator.calculate(ts, ms, t.pointsForWin, t.pointsForDraw, t.pointsForLoss)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Wybrana w formularzu data turnieju (zanim zapiszesz). Przeżywa obrót ekranu.
    var tournamentDraftDate: Long? = null

    fun saveTournament(
        name: String, discipline: String, date: Long,
        win: Int?, draw: Int?, loss: Int?, durationMin: Int?,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            onResult(repo.saveTournament(tournament.value, name, discipline, date, win, draw, loss, durationMin))
        }
    }

    fun addTeam(name: String, onResult: (String?) -> Unit) {
        val t = tournament.value ?: return onResult("Najpierw zapisz turniej.")
        viewModelScope.launch { onResult(repo.addTeam(t.id, name)) }
    }

    fun deleteTeam(team: Team) {
        viewModelScope.launch { repo.deleteTeam(team) }
    }

    fun saveMatch(match: Match, onResult: (String?) -> Unit) {
        viewModelScope.launch { onResult(repo.saveMatch(match)) }
    }

    fun deleteMatch(match: Match) {
        viewModelScope.launch { repo.deleteMatch(match) }
    }
    fun clearAll(onDone: () -> Unit) {
        viewModelScope.launch {
            repo.clearAll()
            selectedTeamId.value = null     // wyczyść filtr terminarza
            tournamentDraftDate = null
            onDone()
        }
    }
    fun generateRoundRobin(onResult: (String?) -> Unit) {
        val t = tournament.value ?: return onResult("Najpierw zapisz turniej.")
        viewModelScope.launch { onResult(repo.generateRoundRobin(t)) }
    }
}