package pl.mawi.TeleTurniej.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import pl.mawi.TeleTurniej.R
import pl.mawi.TeleTurniej.data.Tournament
import pl.mawi.TeleTurniej.databinding.FragmentTournamentBinding

class TournamentFragment : Fragment() {

    // "binding" to dostęp do widoków z fragment_tournament.xml.
    // Widoki istnieją tylko między onCreateView a onDestroyView, stąd wersja z "?" (może być puste).
    private var _binding: FragmentTournamentBinding? = null
    private val binding get() = _binding!!

    // Wspólna "tablica ogłoszeń" (AppViewModel) dzielona przez wszystkie ekrany.
    private val vm: AppViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTournamentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // savedInstanceState != null znaczy, że ekran jest odtwarzany (np. po obrocie telefonu).
        // Android sam przywraca wtedy wpisany tekst, więc nie nadpisujemy go danymi z bazy.
        var formFilled = savedInstanceState != null

        if (savedInstanceState == null) {
            // Wartości domyślne dla nowego turnieju.
            binding.etWin.setText("3")
            binding.etDraw.setText("1")
            binding.etLoss.setText("0")
            if (vm.tournamentDraftDate == null) vm.tournamentDraftDate = DateFormats.todayMidnight()
            binding.etDate.setText(DateFormats.day(vm.tournamentDraftDate!!))
        }

        binding.etDate.setOnClickListener { openDatePicker() }
        binding.btnSave.setOnClickListener { onSaveClicked() }

        // Obserwujemy turniej z bazy. repeatOnLifecycle(STARTED): nasłuchuj tylko gdy ekran jest widoczny.
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.tournament.collect { t ->
                    // Pusty stan: bez turnieju pokazujemy podpowiedź.
                    binding.tvHint.visibility = if (t == null) View.VISIBLE else View.GONE
                    // Pierwszy raz, gdy turniej jest w bazie: wypełnij nim formularz (edycja).
                    if (!formFilled && t != null) {
                        fillForm(t)
                        formFilled = true
                    }
                }
            }
        }
    }

    private fun fillForm(t: Tournament) {
        binding.etName.setText(t.name)
        binding.etDiscipline.setText(t.discipline)
        vm.tournamentDraftDate = t.date
        binding.etDate.setText(DateFormats.day(t.date))
        binding.etWin.setText(t.pointsForWin.toString())
        binding.etDraw.setText(t.pointsForDraw.toString())
        binding.etLoss.setText(t.pointsForLoss.toString())
        binding.etDuration.setText(t.matchDurationMin?.toString() ?: "")  // null → puste pole
    }

    private fun openDatePicker() {
        val current = vm.tournamentDraftDate ?: DateFormats.todayMidnight()
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(getString(R.string.tournament_date))
            .setSelection(DateFormats.localToUtcMidnight(current))
            .build()
        picker.addOnPositiveButtonClickListener { utcMillis ->
            val local = DateFormats.utcToLocalMidnight(utcMillis)
            vm.tournamentDraftDate = local
            binding.etDate.setText(DateFormats.day(local))
        }
        picker.show(childFragmentManager, "datePicker")
    }

    private fun onSaveClicked() {
        // Czas meczu jest opcjonalny: puste pole = null (brak określonego czasu).
        val durationText = binding.etDuration.text.toString().trim()
        val duration = durationText.toIntOrNull()
        if (durationText.isNotEmpty() && duration == null) {
            showError(getString(R.string.error_duration_number))
            return
        }
        val date = vm.tournamentDraftDate
        if (date == null) {
            showError(getString(R.string.error_pick_date))
            return
        }

        // Pozostałe reguły sprawdza Rules.kt. My tylko przekazujemy to, co wpisano.
        vm.saveTournament(
            name = binding.etName.text.toString(),
            discipline = binding.etDiscipline.text.toString(),
            date = date,
            win = binding.etWin.text.toString().trim().toIntOrNull(),
            draw = binding.etDraw.text.toString().trim().toIntOrNull(),
            loss = binding.etLoss.text.toString().trim().toIntOrNull(),
            durationMin = duration
        ) { error ->
            // Ten kod wykona się później, gdy zapis się skończy. Ekran mógł już zniknąć, stąd "?".
            _binding?.let { b ->
                if (error == null) {
                    b.tvError.visibility = View.GONE
                    Snackbar.make(b.root, R.string.tournament_saved, Snackbar.LENGTH_SHORT).show()
                } else {
                    showError(error)
                }
            }
        }
    }

    private fun showError(message: String) {
        binding.tvError.text = message
        binding.tvError.visibility = View.VISIBLE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null   // zwolnij widoki, żeby nie trzymać ich w pamięci
    }
}