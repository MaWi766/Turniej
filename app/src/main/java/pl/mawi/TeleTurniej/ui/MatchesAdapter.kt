package pl.mawi.TeleTurniej.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import pl.mawi.TeleTurniej.R
import pl.mawi.TeleTurniej.data.MatchStatus
import pl.mawi.TeleTurniej.databinding.ItemMatchBinding

private val dateTimeFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("pl", "PL"))

private object MatchDiff : DiffUtil.ItemCallback<MatchItem>() {
    override fun areItemsTheSame(oldItem: MatchItem, newItem: MatchItem): Boolean {
        return oldItem.match.id == newItem.match.id
    }

    override fun areContentsTheSame(oldItem: MatchItem, newItem: MatchItem): Boolean {
        return oldItem == newItem
    }
}

// onClick to "funkcja do zawołania po dotknięciu wiersza". Dostajemy ją od ekranu.
class MatchesAdapter(private val onClick: (MatchItem) -> Unit) :
    ListAdapter<MatchItem, MatchesAdapter.MatchViewHolder>(MatchDiff) {

    class MatchViewHolder(val binding: ItemMatchBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MatchViewHolder {
        val binding = ItemMatchBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MatchViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MatchViewHolder, position: Int) {
        val item = getItem(position)
        val m = item.match
        val ctx = holder.binding.root.context
        val b = holder.binding

        b.tvWhen.text = ctx.getString(
            R.string.match_when_field,
            dateTimeFormat.format(Date(m.startTime)),
            m.field
        )
        b.tvTeams.text = ctx.getString(R.string.match_vs, item.homeName, item.awayName)
        b.tvStatus.text = ctx.getString(
            if (m.status == MatchStatus.PLAYED) R.string.status_played else R.string.status_scheduled
        )

        val hs = m.homeScore
        val aws = m.awayScore
        b.tvScore.text = if (m.status == MatchStatus.PLAYED && hs != null && aws != null) {
            ctx.getString(R.string.match_score, hs, aws)
        } else {
            ctx.getString(R.string.match_no_score)
        }

        b.root.setOnClickListener { onClick(item) }   // dotknięcie wiersza = otwórz mecz
    }
}