package com.lhriskmanagementsecurity.ui.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.lhriskmanagementsecurity.R
import com.lhriskmanagementsecurity.data.remote.model.LocationHistoryItem

class HistoryAdapterTracking :
    RecyclerView.Adapter<HistoryAdapterTracking.HistoryViewHolder>() {

    private val items = mutableListOf<LocationHistoryItem>()

    fun submit(list: List<LocationHistoryItem>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_supervisor_history, parent, false)
        return HistoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class HistoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val tvTimestamp: TextView = itemView.findViewById(R.id.tvTimestamp)
        private val tvCoordinates: TextView = itemView.findViewById(R.id.tvCoordinates)
        private val tvSites: TextView = itemView.findViewById(R.id.tvSites)

        fun bind(item: LocationHistoryItem) {
            tvTimestamp.text = "⏱ ${item.timestamp ?: "N/A"}"

            val lat = item.coordinates?.lat ?: 0.0
            val lng = item.coordinates?.lng ?: 0.0
            tvCoordinates.text = "📍 $lat, $lng"

            tvSites.text = "🏢 Active Sites: ${item.active_sites?.joinToString() ?: "—"}"
        }
    }
}
