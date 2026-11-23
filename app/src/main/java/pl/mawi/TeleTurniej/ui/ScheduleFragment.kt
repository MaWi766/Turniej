package pl.mawi.TeleTurniej.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import pl.mawi.TeleTurniej.R
import pl.mawi.TeleTurniej.data.Team
import pl.mawi.TeleTurniej.databinding.FragmentScheduleBinding
import androidx.core.os.bundleOf
import androidx.navigation.fragment.findNavController
class ScheduleFragment : Fragment() {

    private var _binding: FragmentScheduleBinding? = null
    private val binding get() = _binding!!
    private val vm: AppViewModel by activityViewModels()
    private val adapter = MatchesAdapter { item -> openMatch(item.match.id) }

    // Ostatnio otrzymane dane. render() na ich podstawie ustawia, co widać na ekranie.
    private var hasTournament = false
    private var teamCount = 0
    private var items: List<MatchItem> = emptyList()

    // Id drużyn w takiej samej kolejności jak pozycje na liście rozwijanej.
    // Pierwsza pozycja ("Wszystkie drużyny") ma id null.
    private var filterIds: List<Long?> = listOf(null)

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentScheduleBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvMatches.layoutManager = LinearLayoutManager(requireContext())
        binding.rvMatches.adapter = adapter
        binding.btnAddMatch.setOnClickListener { openMatch(0L) }
        // Wybór z listy rozwijanej ustawia filtr we wspólnym ViewModelu.
        binding.actvFilter.setOnItemClickListener { _, _, position, _ ->
            vm.selectedTeamId.value = filterIds[position]
        }

        binding.btnGenerate.setOnClickListener {
            vm.generateRoundRobin { error ->
                _binding?.let { b ->
                    if (error == null) {
                        b.tvScheduleError.visibility = View.GONE
                        Snackbar.make(b.root, R.string.schedule_generated, Snackbar.LENGTH_SHORT).show()
                    } else {
                        b.tvScheduleError.text = error
                        b.tvScheduleError.visibility = View.VISIBLE
                    }
                }
            }
        }

        // Trzy niezależne subskrypcje: turniej, drużyny, lista meczów.
        // Każda tylko zapamiętuje najnowsze dane i woła render().
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.tournament.collect { t ->
                        hasTournament = t != null
                        render()
                    }
                }
                launch {
                    vm.teams.collect { teams ->
                        teamCount = teams.size
                        setupFilter(teams)
                        render()
                    }
                }
                launch {
                    vm.matchItems.collect { list ->
                        items = list
                        adapter.submitList(list)
                        render()
                    }
                }
            }
        }
    }

    // Buduje listę rozwijaną: "Wszystkie drużyny" + nazwy drużyn.
    private fun setupFilter(teams: List<Team>) {
        val names = listOf(getString(R.string.schedule_all_teams)) + teams.map { it.name }
        filterIds = listOf<Long?>(null) + teams.map { it.id }

        binding.actvFilter.setAdapter(
            ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, names)
        )

        // Jeśli wybrana wcześniej drużyna już nie istnieje (np. usunięta), wróć do "wszystkich".
        var index = filterIds.indexOf(vm.selectedTeamId.value)
        if (index < 0) {
            vm.selectedTeamId.value = null
            index = 0
        }
        // false = nie uruchamiaj filtrowania podpowiedzi, tylko ustaw tekst.
        binding.actvFilter.setText(names[index], false)
    }

    // Jedno miejsce, które decyduje, co widać na ekranie (jak w ekranie drużyn).
    private fun render() {
        binding.controls.visibility = if (hasTournament) View.VISIBLE else View.GONE

        val emptyText: String? = when {
            !hasTournament -> getString(R.string.schedule_no_tournament)
            teamCount < 2 -> getString(R.string.schedule_need_teams)
            items.isEmpty() && vm.selectedTeamId.value == null -> getString(R.string.schedule_empty)
            items.isEmpty() -> getString(R.string.schedule_empty_team)
            else -> null   // są mecze do pokazania
        }
        binding.tvScheduleEmpty.visibility = if (emptyText == null) View.GONE else View.VISIBLE
        if (emptyText != null) binding.tvScheduleEmpty.text = emptyText
    }
    // Otwiera szczegóły meczu. 0 oznacza "nowy mecz".
    private fun openMatch(id: Long) {
        findNavController().navigate(R.id.matchDetailFragment, bundleOf("matchId" to id))
    }
    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvMatches.adapter = null
        _binding = null
    }
}