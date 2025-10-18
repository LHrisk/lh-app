package com.lhriskmanagementsecurity.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.lhriskmanagementsecurity.data.remote.model.RecentActivity
import com.lhriskmanagementsecurity.databinding.ItemRecentActivity2Binding
import java.text.SimpleDateFormat
import java.util.*

class RecentActivityAdapter_2(
    private val items: List<RecentActivity>
) : RecyclerView.Adapter<RecentActivityAdapter_2.RecentViewHolder>() {

    inner class RecentViewHolder(val binding: ItemRecentActivity2Binding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecentViewHolder {
        val binding = ItemRecentActivity2Binding.inflate(LayoutInflater.from(parent.context), parent, false)
        return RecentViewHolder(binding)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: RecentViewHolder, position: Int) {
        val item = items[position]
        with(holder.binding) {
            tvScannerName2.text = item.scannerName
            tvScannerType2.text = "${item.scannerType} • ${item.site}"

            val input = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS", Locale.getDefault())
            val output = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            val formattedDate = runCatching { output.format(input.parse(item.scannedAt)!!) }
                .getOrDefault(item.scannedAt)

            tvScannedAt2.text = formattedDate
            tvAddress2.text = item.address?.takeIf { it.isNotBlank() } ?: "No address available"
        }
    }
}
