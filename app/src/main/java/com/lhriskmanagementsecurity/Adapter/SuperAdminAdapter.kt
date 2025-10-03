package com.lhriskmanagementsecurity.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.lhriskmanagementsecurity.data.remote.StateAdmin
import com.lhriskmanagementsecurity.databinding.ItemAdminBinding

class SuperAdminAdapter(private val admins: List<StateAdmin>) :
    RecyclerView.Adapter<SuperAdminAdapter.SuperAdminViewHolder>() {

    inner class SuperAdminViewHolder(val binding: ItemAdminBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SuperAdminViewHolder {
        val binding = ItemAdminBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return SuperAdminViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SuperAdminViewHolder, position: Int) {
        val admin = admins[position]
        holder.binding.tvName.text = admin.name
        holder.binding.tvEmail.text = admin.email
        holder.binding.tvState.text = admin.state
        holder.binding.tvActive.text = if (admin.isActive) "Active" else "Inactive"
    }

    override fun getItemCount() = admins.size
}
