// In com.lhriskmanagementsecurity.Adapter.SiteAdapter.kt

package com.lhriskmanagementsecurity.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.lhriskmanagementsecurity.data.remote.model.SiteWrapper
import com.lhriskmanagementsecurity.databinding.ItemSiteBinding
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Date

// Update the adapter to use the new SiteWrapper data class
class SiteAdapter : ListAdapter<SiteWrapper, SiteAdapter.SiteViewHolder>(SiteDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SiteViewHolder {
        val binding = ItemSiteBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return SiteViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SiteViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class SiteViewHolder(private val binding: ItemSiteBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(siteWrapper: SiteWrapper) {
            // The "sites" field is a list of strings, so join them for display
            binding.tvSiteName.text = siteWrapper.sites.joinToString(", ")
            binding.tvQrLocations.text = "Sites: ${siteWrapper.qrLocationsCount}"
            // There is no "created_at" field in this response, so you can hide this TextView
            binding.tvCreatedAt.visibility = View.GONE
        }
    }
}

// Update DiffUtil to use the new SiteWrapper
class SiteDiffCallback : DiffUtil.ItemCallback<SiteWrapper>() {
    override fun areItemsTheSame(oldItem: SiteWrapper, newItem: SiteWrapper): Boolean {
        // Use a unique combination of fields for identification
        return oldItem.sites.firstOrNull() == newItem.sites.firstOrNull() &&
                oldItem.qrLocationsCount == newItem.qrLocationsCount
    }

    override fun areContentsTheSame(oldItem: SiteWrapper, newItem: SiteWrapper): Boolean {
        return oldItem == newItem
    }
}