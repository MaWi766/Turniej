package pl.mawi.TeleTurniej.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.util.Calendar
import java.util.Locale
import pl.mawi.TeleTurniej.R
import pl.mawi.TeleTurniej.data.Match
import pl.mawi.TeleTurniej.data.MatchStatus
import pl.mawi.TeleTurniej.data.Team
import pl.mawi.TeleTurniej.databinding.FragmentMatchDetailBinding

class MatchDetailFragment : Fragment() {

    private var _binding: FragmentMatchDetailBinding? = null
    private val binding get() = _binding!!

    private val vm: pl.mawi.TeleTurniej.ui.AppViewModel by activityViewModels()   // wspólne dane aplikacji
    private val form: MatchFormViewModel by viewModels()   // kieszeń tego formularza

    private var matchId = 0L          // 0 = nowy mecz, inaczej numer edytowanego meczu
    private var existing: Match? = null
    private var teams: List<Team> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        matchId = arguments?.getLong("matchId") ?: 0L   // numer przekazany z Terminarza
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMatchDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        teams = vm.teams.value
        existing = if (matchId == 0L) null else vm.matches.value.firstOrNull { it.id == matchId }

        // Listy rozwijane z nazwami drużyn. Po wyborze zapamiętujemy numer drużyny.
        val names = teams.map { it.name }
        binding.actvHome.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, names))
        binding.actvAway.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, names))
        binding.actvHome.setOnItemClickListener { _, _, pos, _ -> form.homeId = teams[pos].id }
        binding.actvAway.setOnItemClickListener { _, _, pos, _ -> form.awayId = teams[pos].id }
        binding.btnCancelMatch.setOnClickListener { findNavController().popBackStack() }
        // Wypełnij formularz danymi meczu tylko RAZ (nie po obrocie ekranu).
        if (!form.loaded) {
            initForm()
            form.loaded = true
        }
        showDraft()

        binding.etDay.setOnClickListener { pickDay() }
        binding.etTime.setOnClickListener { pickTime() }
        binding.cbPlayed.setOnCheckedChangeListener { _, _ -> updateScoreVisibility() }
        binding.btnSaveMatch.setOnClickListener { save() }
        binding.btnDeleteMatch.setOnClickListener { confirmDelete() }
    }

    // Pierwsze wypełnienie: dane istniejącego meczu albo wartości domyślne dla nowego.
    private fun initForm() {
        val m = existing
        if (m != null) {
            form.homeId = m.homeTeamId
            form.awayId = m.awayTeamId
            val cal = Calendar.getInstance().apply { timeInMillis = m.startTime }
            form.hour = cal.get(Calendar.HOUR_OF_DAY)
            form.minute = cal.get(Calendar.MINUTE)
            cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
            form.day = cal.timeInMillis
            binding.etField.setText(m.field)
            binding.cbPlayed.isChecked = m.status == MatchStatus.PLAYED
            binding.etHomeScore.setText(m.homeScore?.toString() ?: "")
            binding.etAwayScore.setText(m.awayScore?.toString() ?: "")
        } else {
            form.day = vm.tournament.value?.date ?: Dates.todayMidnight()
            binding.etField.setText("Boisko 1")
        }
    }

    // Pokazuje w polach to, co jest w kieszeni (drużyny, data, godzina).
    private fun showDraft() {
        binding.tvFormTitle.text = getString(
            if (existing == null) R.string.match_title_new else R.string.match_title_edit
        )
        binding.actvHome.setText(teams.firstOrNull { it.id == form.homeId }?.name ?: "", false)
        binding.actvAway.setText(teams.firstOrNull { it.id == form.awayId }?.name ?: "", false)
        binding.etDay.setText(form.day?.let { Dates.day(it) } ?: "")
        binding.etTime.setText(String.format(Locale("pl", "PL"), "%02d:%02d", form.hour, form.minute))
        binding.btnDeleteMatch.visibility = if (existing == null) View.GONE else View.VISIBLE
        updateScoreVisibility()
    }

    private fun updateScoreVisibility() {
        binding.scoreBlock.visibility = if (binding.cbPlayed.isChecked) View.VISIBLE else View.GONE
    }

    private fun pickDay() {
        val current = form.day ?: Dates.todayMidnight()
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(getString(R.string.match_day))
            .setSelection(Dates.localToUtcMidnight(current))
            .build()
        picker.addOnPositiveButtonClickListener { utcMillis ->
            form.day = Dates.utcToLocalMidnight(utcMillis)
            showDraft()
        }
        picker.show(childFragmentManager, "dayPicker")
    }

    private fun pickTime() {
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(form.hour)
            .setMinute(form.minute)
            .build()
        picker.addOnPositiveButtonClickListener {
            form.hour = picker.hour
            form.minute = picker.minute
            showDraft()
        }
        picker.show(childFragmentManager, "timePicker")
    }

    // Składa dzień + godzinę w jedną liczbę (milisekundy) zapisywaną w bazie.
    private fun startTime(): Long? {
        val day = form.day ?: return null
        return Calendar.getInstance().apply {
            timeInMillis = day
            set(Calendar.HOUR_OF_DAY, form.hour)
            set(Calendar.MINUTE, form.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun save() {
        val tournament = vm.tournament.value
        if (tournament == null) {
            showError(getString(R.string.match_error_no_tournament))
            return
        }
        val homeId = form.homeId
        val awayId = form.awayId
        if (homeId == null || awayId == null) {
            showError(getString(R.string.match_error_teams))
            return
        }
        val start = startTime()
        if (start == null) {
            showError(getString(R.string.match_error_day))
            return
        }

        val played = binding.cbPlayed.isChecked
        // Wynik czytamy tylko dla meczu rozegranego. Dla zaplanowanego zostaje null.
        val homeScore = if (played) binding.etHomeScore.text.toString().trim().toIntOrNull() else null
        val awayScore = if (played) binding.etAwayScore.text.toString().trim().toIntOrNull() else null

        val match = Match(
            id = existing?.id ?: 0,
            tournamentId = tournament.id,
            homeTeamId = homeId,
            awayTeamId = awayId,
            startTime = start,
            field = binding.etField.text.toString(),
            status = if (played) MatchStatus.PLAYED else MatchStatus.SCHEDULED,
            homeScore = homeScore,
            awayScore = awayScore
        )

        // Wszystkie reguły sprawdza Rules.kt (przez Repository). Ekran tylko pokazuje wynik.
        vm.saveMatch(match) { error ->
            if (_binding != null) {
                if (error == null) {
                    findNavController().popBackStack()   // sukces: wróć do Terminarza
                } else {
                    showError(error)
                }
            }
        }
    }

    private fun confirmDelete() {
        val m = existing ?: return
        val label = teams.firstOrNull { it.id == m.homeTeamId }?.name.orEmpty() + " – " +
                teams.firstOrNull { it.id == m.awayTeamId }?.name.orEmpty()
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.match_delete_title)
            .setMessage(getString(R.string.match_delete_message, label))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                vm.deleteMatch(m)
                findNavController().popBackStack()
            }
            .show()
    }

    private fun showError(message: String) {
        binding.tvMatchError.text = message
        binding.tvMatchError.visibility = View.VISIBLE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

