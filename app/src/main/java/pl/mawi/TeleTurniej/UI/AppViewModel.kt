package pl.mawi.TeleTurniej.UI

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import pl.mawi.TeleTurniej.data.*
import pl.mawi.TeleTurniej.domain.StandingRow
import pl.mawi.TeleTurniej.domain.StandingsCalculator

// Mecz + czytelne nazwy drużyn: tego potrzebuje lista terminarza.
data class MatchItem(val match: Match, val homeName: String, val awayName: String)

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = Repository(AppDatabase.get(app))

    // StateFlow = strumień, który ZAWSZE ma bieżącą wartość (.value). Ekrany go obserwują.
    val tournament: StateFlow<Tournament?> = repo.observeTournament()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // Drużyny bieżącego turnieju. flatMapLatest: gdy zmieni się turniej, przełącz się na nowy strumień.
    val teams: StateFlow<List<Team>> = tournament
        .flatMapLatest { t -> if (t == null) flowOf(emptyList()) else repo.observeTeams(t.id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val matches: StateFlow<List<Match>> = tournament
        .flatMapLatest { t -> if (t == null) flowOf(emptyList()) else repo.observeMatches(t.id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Filtr terminarza: null = wszystkie drużyny, inaczej ID wybranej drużyny.
    val selectedTeamId = MutableStateFlow<Long?>(null)

    // Lista do terminarza: mecze (chronologicznie, bo DAO sortuje po czasie) po filtrze, z nazwami.
    val matchItems: StateFlow<List<MatchItem>> =
        combine(teams, matches, selectedTeamId) { ts, ms, sel ->
            val names = ts.associate { it.id to it.name }
            ms.filter { sel == null || it.homeTeamId == sel || it.awayTeamId == sel }
                .map { MatchItem(it, names[it.homeTeamId] ?: "?", names[it.awayTeamId] ?: "?") }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Tabela. combine odpala się przy KAŻDEJ zmianie turnieju, drużyn lub meczów,
    // więc po zapisie wyniku tabela przelicza się sama.
    val standings: StateFlow<List<StandingRow>> =
        combine(tournament, teams, matches) { t, ts, ms ->
            if (t == null) emptyList()
            else StandingsCalculator.calculate(ts, ms, t.pointsForWin, t.pointsForDraw, t.pointsForLoss)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Wybrana w formularzu data turnieju (zanim zapiszesz). Przeżywa obrót ekranu.
    var tournamentDraftDate: Long? = null

    // --- Akcje. launch { } = uruchom w tle (jak wywołanie async bez await).
    // onResult dostaje null (sukces) albo tekst błędu: ekran sam decyduje, jak go pokazać.

    fun saveTournament(name: String, discipline: String, date: Long,
                       win: Int?, draw: Int?, loss: Int?, durationMin: Int?,
                       onResult: (String?) -> Unit) {
        viewModelScope.launch {
            onResult(repo.saveTournament(tournament.value, name, discipline, date, win, draw, loss, durationMin))
        }
    }

    fun addTeam(name: String, onResult: (String?) -> Unit) {
        val t = tournament.value ?: return onResult("Najpierw zapisz turniej.")
        viewModelScope.launch { onResult(repo.addTeam(t.id, name)) }
    }

    fun deleteTeam(team: Team) { viewModelScope.launch { repo.deleteTeam(team) } }

    fun saveMatch(match: Match, onResult: (String?) -> Unit) {
        viewModelScope.launch { onResult(repo.saveMatch(match)) }
    }

    fun deleteMatch(match: Match) { viewModelScope.launch { repo.deleteMatch(match) } }

    fun generateRoundRobin(onResult: (String?) -> Unit) {
        val t = tournament.value ?: return onResult("Najpierw zapisz turniej.")
        viewModelScope.launch { onResult(repo.generateRoundRobin(t)) }
    }
}