package com.lhriskmanagementsecurity.Adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.lhriskmanagementsecurity.data.remote.model.SupervisorDto2 // Use SupervisorDto2
import com.lhriskmanagementsecurity.databinding.ItemSupervisorBinding // Your item layout binding

class SupervisorAdapter(
    private val supervisors: MutableList<SupervisorDto2> = mutableListOf(),
    private val onSupervisorClick: (SupervisorDto2) -> Unit
) : RecyclerView.Adapter<SupervisorAdapter.SupervisorViewHolder>() {

    fun submitList(list: List<SupervisorDto2>) {
        supervisors.clear()
        supervisors.addAll(list)
        notifyDataSetChanged()
    }


    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SupervisorViewHolder {
        val binding = ItemSupervisorBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return SupervisorViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SupervisorViewHolder, position: Int) {
        val supervisor = supervisors[position]
        holder.bind(supervisor)
    }

    override fun getItemCount(): Int = supervisors.size

    inner class SupervisorViewHolder(private val binding: ItemSupervisorBinding) :
        RecyclerView.ViewHolder(binding.root) {

        init {
            binding.root.setOnClickListener {
                onSupervisorClick(supervisors[adapterPosition])
            }
        }

        fun bind(supervisor: SupervisorDto2) {
            binding.tvSupervisorName.text = "Name: ${supervisor.name}"
            binding.tvSupervisorEmail.text = "Email: ${supervisor.email}"
            binding.tvSupervisorArea.text = "Area: ${supervisor.areaCity}"
            binding.tvSupervisorPhone.text = "Phone: ${supervisor.phone ?: "N/A"}"
            binding.tvSupervisorStatus.text =
                "Status: ${if (supervisor.isActive) "Active" else "Inactive"}"
            binding.tvSupervisorId.text = "ID: ${supervisor.id}"
            binding.tvSupervisorCode.text = "Code: ${supervisor.code ?: "N/A"}"
            binding.tvSupervisorCreated.text = "Created: ${supervisor.createdAt}"
            binding.tvSupervisorUpdated.text = "Updated: ${supervisor.updatedAt}"
            binding.tvSupervisorLastLogin.text = "Last Login: ${supervisor.lastLogin ?: "N/A"}"
        }
    }

}