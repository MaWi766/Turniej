package pl.mawi.TeleTurniej.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import pl.mawi.TeleTurniej.R
import pl.mawi.TeleTurniej.databinding.ItemStandingBinding
import pl.mawi.TeleTurniej.domain.StandingRow

class StandingsAdapter : RecyclerView.Adapter<StandingsAdapter.RowHolder>() {

    private var rows: List<StandingRow> = emptyList()

    class RowHolder(val binding: ItemStandingBinding) : RecyclerView.ViewHolder(binding.root)

    // Podmienia dane i odświeża całą listę.
    fun submit(newRows: List<StandingRow>) {
        rows = newRows
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = rows.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RowHolder {
        val binding = ItemStandingBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return RowHolder(binding)
    }

    override fun onBindViewHolder(holder: RowHolder, position: Int) {
        val r = rows[position]
        val b = holder.binding
        val ctx = b.root.context

        b.tvPos.text = (position + 1).toString()      // miejsce = pozycja na liście + 1
        b.tvName.text = r.team.name
        b.tvPlayed.text = r.played.toString()
        b.tvWon.text = r.won.toString()
        b.tvDrawn.text = r.drawn.toString()
        b.tvLost.text = r.lost.toString()
        b.tvBalance.text = ctx.getString(R.string.standings_balance, r.scored, r.conceded)
        // Różnica ze znakiem: +3, 0, -2
        b.tvDiff.text = if (r.difference > 0) "+${r.difference}" else r.difference.toString()
        b.tvPoints.text = r.points.toString()
    }
}