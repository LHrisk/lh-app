// In a new file: com.lhriskmanagementsecurity.Adapter.GuardsAdapter.kt
package com.lhriskmanagementsecurity.Adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.lhriskmanagementsecurity.data.remote.model.Guard
import com.lhriskmanagementsecurity.databinding.ItemGuardBinding // Create this binding
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Date

class GuardsAdapter : ListAdapter<Guard, GuardsAdapter.GuardViewHolder>(GuardDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GuardViewHolder {
        val binding = ItemGuardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return GuardViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GuardViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class GuardViewHolder(private val binding: ItemGuardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(guard: Guard) {
            binding.tvGuardName.text = guard.name
            binding.tvGuardEmail.text = guard.email
            binding.tvGuardPhone.text = guard.phone
        }
    }
}

class GuardDiffCallback : DiffUtil.ItemCallback<Guard>() {
    override fun areItemsTheSame(oldItem: Guard, newItem: Guard): Boolean {
        return oldItem.guardId == newItem.guardId
    }

    override fun areContentsTheSame(oldItem: Guard, newItem: Guard): Boolean {
        return oldItem == newItem
    }
}