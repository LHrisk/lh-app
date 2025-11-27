package com.lhriskmanagementsecurity.ui.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.lhriskmanagementsecurity.R
import com.lhriskmanagementsecurity.data.remote.model.SupervisorLocationInfo

class SupervisorAdapterTracking(
    private val onItemClick: (SupervisorLocationInfo) -> Unit,
    private val onLongClick: (SupervisorLocationInfo) -> Unit
) : RecyclerView.Adapter<SupervisorAdapterTracking.SupervisorViewHolder>() {

    private val items = mutableListOf<SupervisorLocationInfo>()

    fun submit(list: List<SupervisorLocationInfo>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SupervisorViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_tracking_supervisor, parent, false)
        return SupervisorViewHolder(v)
    }

    override fun onBindViewHolder(holder: SupervisorViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount() = items.size

    inner class SupervisorViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val tvName: TextView = view.findViewById(R.id.tvName)
        private val tvSite: TextView = view.findViewById(R.id.tvSite)
        private val tvTime: TextView = view.findViewById(R.id.tvTime)
        private val tvCity: TextView = view.findViewById(R.id.tvCity)
        private val tvCoordinates: TextView = view.findViewById(R.id.tvCoordinates)
        private val tvStatus: TextView = view.findViewById(R.id.tvStatus)


        fun bind(item: SupervisorLocationInfo) {
            tvName.text = item.supervisor_name
            tvSite.text = "Sites: ${item.active_sites?.joinToString()}"
            tvTime.text = "Last Update: ${item.last_update}"

            tvCity.text = "City: ${item.area_city ?: "—"}"
            tvCoordinates.text = "Coordinates: ${item.coordinates?.lat}, ${item.coordinates?.lng}"
            tvStatus.text = if (item.is_at_site) "Status: At Site" else "Status: Not at Site"

            itemView.setOnClickListener { onItemClick(item) }
            itemView.setOnLongClickListener {
                onLongClick(item)
                true
            }
        }

    }
}
