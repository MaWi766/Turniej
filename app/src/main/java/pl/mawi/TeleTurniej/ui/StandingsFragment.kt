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
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.launch
import pl.mawi.TeleTurniej.R
import pl.mawi.TeleTurniej.data.Tournament
import pl.mawi.TeleTurniej.databinding.FragmentStandingsBinding
import pl.mawi.TeleTurniej.domain.StandingRow

class StandingsFragment : Fragment() {

    private var _binding: FragmentStandingsBinding? = null
    private val binding get() = _binding!!
    private val vm: AppViewModel by activityViewModels()
    private val adapter = StandingsAdapter()

    // Ostatnio otrzymane dane. render() na ich podstawie ustawia, co widać.
    private var tournament: Tournament? = null
    private var rows: List<StandingRow> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStandingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvStandings.layoutManager = LinearLayoutManager(requireContext())
        binding.rvStandings.adapter = adapter

        // Dwie niezależne subskrypcje. Każda zapamiętuje najnowsze dane i woła render().
        // vm.standings jest wyliczane z meczów, więc po każdej zmianie wyniku
        // dostajemy tu świeżą tabelę bez żadnego przycisku "odśwież".
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.tournament.collect { t ->
                        tournament = t
                        render()
                    }
                }
                launch {
                    vm.standings.collect { list ->
                        rows = list
                        adapter.submit(list)
                        render()
                    }
                }
            }
        }
    }

    // Jedno miejsce, które decyduje, co widać na ekranie.
    private fun render() {
        val t = tournament
        val emptyText: String? = when {
            t == null -> getString(R.string.standings_no_tournament)
            rows.isEmpty() -> getString(R.string.standings_no_teams)
            else -> null   // są drużyny do pokazania
        }

        binding.tvStandingsEmpty.visibility = if (emptyText == null) View.GONE else View.VISIBLE
        if (emptyText != null) binding.tvStandingsEmpty.text = emptyText

        val showTable = emptyText == null && t != null
        binding.headerRow.visibility = if (showTable) View.VISIBLE else View.GONE
        binding.tvRules.visibility = if (showTable) View.VISIBLE else View.GONE
        if (showTable && t != null) {
            binding.tvRules.text = getString(R.string.standings_legend) + "\n" +
                    getString(
                        R.string.standings_rules,
                        t.pointsForWin, t.pointsForDraw, t.pointsForLoss
                    )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvStandings.adapter = null
        _binding = null
    }
}