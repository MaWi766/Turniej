package pl.mawi.TeleTurniej.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import pl.mawi.TeleTurniej.R
import pl.mawi.TeleTurniej.data.Team
import pl.mawi.TeleTurniej.databinding.FragmentTeamsBinding

class TeamsFragment : Fragment() {

    private var _binding: FragmentTeamsBinding? = null
    private val binding get() = _binding!!
    private val vm: AppViewModel by activityViewModels()   // wspólna "tablica ogłoszeń"

    // Adapter dostaje funkcję: "gdy ktoś kliknie kosz, zapytaj o potwierdzenie".
    private val adapter = TeamsAdapter { team -> confirmDelete(team) }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTeamsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvTeams.layoutManager = LinearLayoutManager(requireContext())  // lista pionowa
        binding.rvTeams.adapter = adapter

        binding.btnAddTeam.setOnClickListener { addTeam() }
        // Klawisz "gotowe" na klawiaturze działa jak przycisk Dodaj.
        binding.etTeamName.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) { addTeam(); true } else false
        }

        // Obserwujemy jednocześnie turniej i drużyny. Gdy zmieni się któreś, odśwież ekran.
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(vm.tournament, vm.teams) { t, teams -> (t != null) to teams }
                    .collect { (hasTournament, teams) -> render(hasTournament, teams) }
            }
        }
    }

    // Ustawia, co ma być widoczne. Cały wygląd ekranu zależy tylko od dwóch rzeczy:
    // "czy jest turniej" i "jaka jest lista drużyn".
    private fun render(hasTournament: Boolean, teams: List<Team>) {
        binding.tvNoTournament.visibility = if (hasTournament) View.GONE else View.VISIBLE
        binding.addRow.visibility = if (hasTournament) View.VISIBLE else View.GONE
        binding.tvTeamCount.visibility = if (hasTournament) View.VISIBLE else View.GONE
        binding.tvTeamCount.text = getString(R.string.teams_count, teams.size)
        binding.tvEmpty.visibility = if (hasTournament && teams.isEmpty()) View.VISIBLE else View.GONE
        adapter.submitList(teams)   // przekazuje nową listę adapterowi (DiffUtil robi resztę)
    }

    private fun addTeam() {
        val name = binding.etTeamName.text.toString()
        vm.addTeam(name) { error ->
            // Ten kod wykona się po zakończeniu zapisu. Ekran mógł już zniknąć, stąd "?".
            _binding?.let { b ->
                if (error == null) {
                    b.etTeamName.text?.clear()            // wyczyść pole po sukcesie
                    b.tvTeamError.visibility = View.GONE
                } else {
                    b.tvTeamError.text = error            // pokaż komunikat z Rules.kt
                    b.tvTeamError.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun confirmDelete(team: Team) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.teams_delete_title)
            .setMessage(getString(R.string.teams_delete_message, team.name))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ -> vm.deleteTeam(team) }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvTeams.adapter = null   // odłącz adapter od widoku, żeby nie wyciekała pamięć
        _binding = null
    }
}