package pl.mawi.TeleTurniej.ui

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import pl.mawi.TeleTurniej.R
import pl.mawi.TeleTurniej.data.Tournament
import pl.mawi.TeleTurniej.databinding.FragmentTournamentBinding

class TournamentFragment : Fragment() {

    private var _binding: FragmentTournamentBinding? = null
    private val binding get() = _binding!!
    private val vm: AppViewModel by activityViewModels()

    // Czy formularz został już wypełniony danymi turnieju z bazy.
    private var formFilled = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTournamentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Po obrocie ekranu Android sam przywraca wpisany tekst, więc go nie nadpisujemy.
        formFilled = savedInstanceState != null

        if (savedInstanceState == null) {
            binding.etWin.setText("3")
            binding.etDraw.setText("1")
            binding.etLoss.setText("0")
            if (vm.tournamentDraftDate == null) vm.tournamentDraftDate = Dates.todayMidnight()
            binding.etDate.setText(Dates.day(vm.tournamentDraftDate!!))
        }

        binding.etDate.setOnClickListener { openDatePicker() }
        binding.btnSave.setOnClickListener { onSaveClicked() }
        binding.btnClear.setOnClickListener { confirmClear() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.tournament.collect { t ->
                    binding.tvHint.visibility = if (t == null) View.VISIBLE else View.GONE
                    // Przycisk czyszczenia ma sens tylko wtedy, gdy turniej istnieje.
                    binding.btnClear.visibility = if (t == null) View.GONE else View.VISIBLE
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
        binding.etDate.setText(Dates.day(t.date))
        binding.etWin.setText(t.pointsForWin.toString())
        binding.etDraw.setText(t.pointsForDraw.toString())
        binding.etLoss.setText(t.pointsForLoss.toString())
        binding.etDuration.setText(t.matchDurationMin?.toString() ?: "")
    }

    // Czysty formularz z wartościami domyślnymi (po wyczyszczeniu danych).
    private fun resetForm() {
        binding.etName.setText("")
        binding.etDiscipline.setText("")
        binding.etWin.setText("3")
        binding.etDraw.setText("1")
        binding.etLoss.setText("0")
        binding.etDuration.setText("")
        vm.tournamentDraftDate = Dates.todayMidnight()
        binding.etDate.setText(Dates.day(vm.tournamentDraftDate!!))
        binding.tvError.visibility = View.GONE
        formFilled = false
    }

    private fun openDatePicker() {
        val current = vm.tournamentDraftDate ?: Dates.todayMidnight()
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(getString(R.string.tournament_date))
            .setSelection(Dates.localToUtcMidnight(current))
            .build()
        picker.addOnPositiveButtonClickListener { utcMillis ->
            val local = Dates.utcToLocalMidnight(utcMillis)
            vm.tournamentDraftDate = local
            binding.etDate.setText(Dates.day(local))
        }
        picker.show(childFragmentManager, "datePicker")
    }

    private fun onSaveClicked() {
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

        vm.saveTournament(
            name = binding.etName.text.toString(),
            discipline = binding.etDiscipline.text.toString(),
            date = date,
            win = binding.etWin.text.toString().trim().toIntOrNull(),
            draw = binding.etDraw.text.toString().trim().toIntOrNull(),
            loss = binding.etLoss.text.toString().trim().toIntOrNull(),
            durationMin = duration
        ) { error ->
            if (_binding != null) {
                if (error == null) {
                    binding.tvError.visibility = View.GONE
                    hideKeyboard()
                    binding.root.smoothScrollTo(0, 0)   // przewiń na górę
                    showMessage(R.string.tournament_saved)
                } else {
                    showError(error)
                }
            }
        }
    }

    private fun confirmClear() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.tournament_clear_title)
            .setMessage(R.string.tournament_clear_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                vm.clearAll {
                    if (_binding != null) {
                        resetForm()
                        showMessage(R.string.tournament_cleared)
                    }
                }
            }
            .show()
    }

    // Pasek z komunikatem pokazany NAD dolnym menu (żeby nie był przysłonięty).
    private fun showMessage(textRes: Int) {
        val root = activity?.findViewById<View>(R.id.root) ?: return
        Snackbar.make(root, textRes, Snackbar.LENGTH_LONG)
            .setAnchorView(R.id.bottom_nav)
            .show()
    }

    private fun hideKeyboard() {
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.root.windowToken, 0)
    }

    private fun showError(message: String) {
        binding.tvError.text = message
        binding.tvError.visibility = View.VISIBLE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}