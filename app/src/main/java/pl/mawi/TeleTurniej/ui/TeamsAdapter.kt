package pl.mawi.TeleTurniej.ui


import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import pl.mawi.TeleTurniej.data.Team
import pl.mawi.TeleTurniej.databinding.ItemTeamBinding

// Mówi DiffUtil, jak porównywać drużyny: "ta sama drużyna" = to samo id,
// "ta sama zawartość" = wszystkie pola jednakowe (data class porównuje je sam).
private object TeamDiff : DiffUtil.ItemCallback<Team>() {
    override fun areItemsTheSame(old: Team, new: Team) = old.id == new.id
    override fun areContentsTheSame(old: Team, new: Team) = old == new
}

// onDelete to "funkcja do zawołania po kliknięciu kosza". Dostajemy ją od ekranu.
class TeamsAdapter(private val onDelete: (Team) -> Unit) :
    ListAdapter<Team, TeamsAdapter.TeamViewHolder>(TeamDiff) {

    // ViewHolder = jeden "wiersz w pamięci" z dostępem do jego widoków.
    class TeamViewHolder(val binding: ItemTeamBinding) : RecyclerView.ViewHolder(binding.root)

    // Wywoływane, gdy trzeba zbudować nowy pusty wiersz z item_team.xml.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TeamViewHolder {
        val binding = ItemTeamBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TeamViewHolder(binding)
    }

    // Wywoływane, gdy wiersz ma pokazać konkretną drużynę: wstawiamy nazwę i podpinamy kosz.
    override fun onBindViewHolder(holder: TeamViewHolder, position: Int) {
        val team = getItem(position)
        holder.binding.tvTeamName.text = team.name
        holder.binding.btnDelete.setOnClickListener { onDelete(team) }
    }
}