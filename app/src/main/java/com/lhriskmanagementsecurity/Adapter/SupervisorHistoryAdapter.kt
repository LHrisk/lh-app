package com.lhriskmanagementsecurity.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.lhriskmanagementsecurity.R
import com.lhriskmanagementsecurity.data.remote.model.SupervisorLocationHistory

class SupervisorHistoryAdapter(
    private val history: List<SupervisorLocationHistory>
) : RecyclerView.Adapter<SupervisorHistoryAdapter.HistoryVH>() {

    inner class HistoryVH(v: View) : RecyclerView.ViewHolder(v) {
        val timestamp = v.findViewById<TextView>(R.id.tvTimestamp)
        val location = v.findViewById<TextView>(R.id.tvLocation)
        val status = v.findViewById<TextView>(R.id.tvStatus)

        fun bind(item: SupervisorLocationHistory) {
            timestamp.text = "Time: ${item.timestamp}"
            location.text = "Lat: ${item.latitude}, Lng: ${item.longitude}"
            status.text =
                "Inside Site: ${item.isInsideSite} (${item.siteName ?: "No Site"})"
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryVH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_history, parent, false)
        return HistoryVH(v)
    }

    override fun onBindViewHolder(holder: HistoryVH, position: Int) {
        holder.bind(history[position])
    }

    override fun getItemCount() = history.size
}
