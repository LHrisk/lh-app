package com.lhriskmanagementsecurity.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.lhriskmanagementsecurity.data.remote.model.RecentActivity
import com.lhriskmanagementsecurity.databinding.ItemRecentActivityDetail2Binding
import java.text.SimpleDateFormat
import java.util.*

class RecentActivityDetailAdapter_2(private val activities: List<RecentActivity>) :
    RecyclerView.Adapter<RecentActivityDetailAdapter_2.ViewHolder>() {

    inner class ViewHolder(val binding: ItemRecentActivityDetail2Binding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemRecentActivityDetail2Binding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun getItemCount() = activities.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val act = activities[position]
        with(holder.binding) {
            tvScannerName2.text = "${act.scannerName} (${act.scannerType})"
            tvSite2.text = "Site: ${act.site}"
            tvQrType2.text = "QR Type: ${act.qrType}"

            val input = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS", Locale.getDefault())
            val output = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            val formatted = runCatching { output.format(input.parse(act.scannedAt)!!) }
                .getOrDefault(act.scannedAt)
            tvScannedAt2.text = "Scanned At: $formatted"

            tvAddress2.text =
                if (act.address.isNullOrBlank()) "Address: (Not Available)" else "Address: ${act.address}"
        }
    }
}
