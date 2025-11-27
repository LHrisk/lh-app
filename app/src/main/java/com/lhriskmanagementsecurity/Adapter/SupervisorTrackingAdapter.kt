package com.lhriskmanagementsecurity.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.lhriskmanagementsecurity.R
import com.lhriskmanagementsecurity.data.remote.model.SupervisorTrackingItem

class SupervisorTrackingAdapter(
    private val list: List<SupervisorTrackingItem>
) : RecyclerView.Adapter<SupervisorTrackingAdapter.SupervisorVH>() {

    inner class SupervisorVH(v: View) : RecyclerView.ViewHolder(v) {
        private val tvName: TextView = v.findViewById(R.id.tvName)
        private val tvLocation: TextView = v.findViewById(R.id.tvLocation)
        private val tvSites: TextView = v.findViewById(R.id.tvSites)

        fun bind(item: SupervisorTrackingItem) {
            tvName.text = "${item.supervisor_name} (${item.area_city ?: "N/A"})"

            tvLocation.text = item.coordinates?.let {
                "Lat: ${it.lat}, Lng: ${it.lng}"
            } ?: "Location Unknown"

            tvSites.text =
                if (item.active_sites.isEmpty()) "Active Sites: None"
                else "Active Sites: ${item.active_sites.joinToString()}"
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SupervisorVH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_supervisor_tracking, parent, false)
        return SupervisorVH(v)
    }

    override fun getItemCount() = list.size

    override fun onBindViewHolder(holder: SupervisorVH, position: Int) =
        holder.bind(list[position])
}
