package pl.mawi.TeleTurniej.ui


import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import pl.mawi.TeleTurniej.data.Team
import pl.mawi.TeleTurniej.databinding.ItemTeamBinding


private object TeamDiff : DiffUtil.ItemCallback<Team>() {
    override fun areItemsTheSame(old: Team, new: Team) = old.id == new.id
    override fun areContentsTheSame(old: Team, new: Team) = old == new
}

class TeamsAdapter(private val onDelete: (Team) -> Unit) :
    ListAdapter<Team, TeamsAdapter.TeamViewHolder>(TeamDiff) {


    class TeamViewHolder(val binding: ItemTeamBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TeamViewHolder {
        val binding = ItemTeamBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TeamViewHolder(binding)
    }


    override fun onBindViewHolder(holder: TeamViewHolder, position: Int) {
        val team = getItem(position)
        holder.binding.tvTeamName.text = team.name
        holder.binding.btnDelete.setOnClickListener { onDelete(team) }
    }
}