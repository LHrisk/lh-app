package com.lhriskmanagementsecurity.Adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.lhriskmanagementsecurity.data.remote.model.RecentActivity
import com.lhriskmanagementsecurity.databinding.ItemRecentActivityBinding

class RecentActivityAdapter(
    private val items: MutableList<RecentActivity> = mutableListOf()
) : RecyclerView.Adapter<RecentActivityAdapter.VH>() {

    fun submit(list: List<RecentActivity>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    inner class VH(val b: ItemRecentActivityBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemRecentActivityBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return VH(binding)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        with(holder.b) {
            // Updated to prioritize guardName
            tvGuard.text = when {
                !item.scannerName.isNullOrBlank() -> item.scannerName
                !item.scannerEmail.isNullOrBlank() -> item.scannerEmail
                !item.scannerId.isNullOrBlank() -> "Supervisor: ${item.scannerId}"
                else -> "Supervisor: -"
            }
            tvQrId.text = "QR: ${item._id ?: "-"}"
            tvTime.text = item.scannedAt ?: item.scannedAt ?: "-"
            tvCoords.text = if (item.deviceLat != null && item.deviceLng != null)
                "Lat: ${item.deviceLat}, Lng: ${item.deviceLng}" else "Lat/Lng: -"
            tvAddress.text = if (!item.address.isNullOrBlank()) item.address else "—"
            tvSite.text = if (!item.site.isNullOrBlank()) "Site: ${item.site}" else "—"
//            tvOrganization.text = if (!item.site.isNullOrBlank()) "Organization: ${item.site}" else "—"
        }
    }
}