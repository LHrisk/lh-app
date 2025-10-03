package com.lhriskmanagementsecurity.Adapter


import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.lhriskmanagementsecurity.data.remote.model.RecentScanDto
import com.lhriskmanagementsecurity.databinding.ItemRecentActivityBinding

class SupervisorRecentAdapter(
    private val items: MutableList<RecentScanDto> = mutableListOf()
) : RecyclerView.Adapter<SupervisorRecentAdapter.VH>() {

    fun submit(list: List<RecentScanDto>) {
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
        val it = items[position]
        with(holder.b) {
            tvGuard.text = when {
                !it.guardEmail.isNullOrBlank() -> it.guardEmail
                !it.guardId.isNullOrBlank() -> "Guard: ${it.guardId}"
                else -> "Guard: -"
            }
            tvQrId.text = "QR: ${it.qrId ?: "-"}"
            tvTime.text = it.timestamp ?: it.scannedAt ?: "-"
            tvCoords.text = if (it.deviceLat != null && it.deviceLng != null)
                "Lat: ${it.deviceLat}, Lng: ${it.deviceLng}" else "Lat/Lng: -"
            val addr = it.formattedAddress ?: it.address
            tvAddress.text = if (!addr.isNullOrBlank()) addr else (it.locationName ?: "—")
        }
    }
}
