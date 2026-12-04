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
import kotlinx.coroutines.launch
import pl.mawi.TeleTurniej.R
import pl.mawi.TeleTurniej.data.Team
import pl.mawi.TeleTurniej.databinding.FragmentTeamsBinding

class TeamsFragment : Fragment() {

    private var _binding: FragmentTeamsBinding? = null
    private val binding get() = _binding!!
    private val vm: AppViewModel by activityViewModels()

    private val adapter = TeamsAdapter { team -> confirmDelete(team) }

    private var hasTournament = false
    private var teams: List<Team> = emptyList()
    private var viewer = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTeamsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvTeams.layoutManager = LinearLayoutManager(requireContext())
        binding.rvTeams.adapter = adapter

        binding.btnAddTeam.setOnClickListener { addTeam() }
        binding.etTeamName.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) { addTeam(); true } else false
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.tournament.collect { t ->
                        hasTournament = t != null
                        render()
                    }
                }
                launch {
                    vm.teams.collect { list ->
                        teams = list
                        adapter.submitList(list)
                        render()
                    }
                }
                launch {
                    vm.viewerMode.collect { v ->
                        viewer = v
                        adapter.canDelete = !v
                        render()
                    }
                }
            }
        }
    }

    private fun render() {
        val canEdit = hasTournament && !viewer
        binding.tvNoTournament.visibility = if (hasTournament) View.GONE else View.VISIBLE
        binding.addRow.visibility = if (canEdit) View.VISIBLE else View.GONE
        if (!canEdit) binding.tvTeamError.visibility = View.GONE
        binding.tvTeamCount.visibility = if (hasTournament) View.VISIBLE else View.GONE
        binding.tvTeamCount.text = getString(R.string.teams_count, teams.size)
        binding.tvEmpty.visibility =
            if (hasTournament && teams.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun addTeam() {
        val name = binding.etTeamName.text.toString()
        vm.addTeam(name) { error ->
            _binding?.let { b ->
                if (error == null) {
                    b.etTeamName.text?.clear()
                    b.tvTeamError.visibility = View.GONE
                } else {
                    b.tvTeamError.text = error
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
        binding.rvTeams.adapter = null
        _binding = null
    }
}