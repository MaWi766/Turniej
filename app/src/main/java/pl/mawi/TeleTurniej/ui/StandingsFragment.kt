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
import android.content.Intent
class StandingsFragment : Fragment() {

    private var _binding: FragmentStandingsBinding? = null
    private val binding get() = _binding!!
    private val vm: AppViewModel by activityViewModels()
    private val adapter = StandingsAdapter()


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
        binding.btnShare.setOnClickListener { shareStandings() }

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


    private fun render() {
        val t = tournament
        val emptyText: String? = when {
            t == null -> getString(R.string.standings_no_tournament)
            rows.isEmpty() -> getString(R.string.standings_no_teams)
            else -> null
        }

        binding.tvStandingsEmpty.visibility = if (emptyText == null) View.GONE else View.VISIBLE
        if (emptyText != null) binding.tvStandingsEmpty.text = emptyText

        val showTable = emptyText == null && t != null
        binding.headerRow.visibility = if (showTable) View.VISIBLE else View.GONE
        binding.tvRules.visibility = if (showTable) View.VISIBLE else View.GONE
        binding.btnShare.visibility = if (showTable) View.VISIBLE else View.GONE
        if (showTable && t != null) {
            binding.tvRules.text = getString(R.string.standings_legend) + "\n" +
                    getString(
                        R.string.standings_rules,
                        t.pointsForWin, t.pointsForDraw, t.pointsForLoss
                    )
        }
    }

    private fun shareStandings() {
        val t = tournament ?: return
        val text = buildString {
            appendLine("${t.name} (${t.discipline})")
            appendLine("Tabela, stan na ${Dates.dateTime(System.currentTimeMillis())}")
            appendLine()
            rows.forEachIndexed { i, r ->
                val diff = if (r.difference > 0) "+${r.difference}" else r.difference.toString()
                appendLine(
                    "${i + 1}. ${r.team.name}: ${r.points} pkt, " +
                            "M ${r.played}, ${r.scored}:${r.conceded} ($diff)"
                )
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, t.name)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(intent, getString(R.string.standings_share_chooser)))
    }
    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvStandings.adapter = null
        _binding = null
    }
}