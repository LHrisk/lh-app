package com.lhriskmanagementsecurity.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.lhriskmanagementsecurity.data.remote.model.SupervisorDto2
import com.lhriskmanagementsecurity.databinding.ItemSupervisorBinding

class SupervisorAdapter(
    private val onClick: (SupervisorDto2) -> Unit
) : RecyclerView.Adapter<SupervisorAdapter.SupervisorViewHolder>() {

    private val supervisors = mutableListOf<SupervisorDto2>()

    fun submitList(list: List<SupervisorDto2>?) {
        supervisors.clear()
        if (list != null) supervisors.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SupervisorViewHolder {
        val binding = ItemSupervisorBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return SupervisorViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SupervisorViewHolder, position: Int) {
        holder.bind(supervisors[position])
    }

    override fun getItemCount(): Int = supervisors.size

    inner class SupervisorViewHolder(private val binding: ItemSupervisorBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(supervisor: SupervisorDto2) {
            // adapt field names to your model
            binding.tvSupervisorName.text = supervisor.name ?: supervisor.name ?: "—"
            binding.tvSupervisorEmail.text = supervisor.email ?: "N/A"
            binding.tvSupervisorArea.text = supervisor.areaCity ?: supervisor.areaCity ?: "—"
            binding.tvSupervisorPhone.text = supervisor.phone ?: "N/A"
            binding.tvSupervisorId.text = supervisor.id ?: supervisor.id ?: "—"

            // other optional fields if present
            binding.tvSupervisorStatus.text = if (supervisor.isActive == true) "Active" else "Inactive"
            binding.tvSupervisorCode.text = supervisor.code ?: "N/A"
            binding.tvSupervisorCreated.text = supervisor.createdAt ?: supervisor.createdAt ?: "N/A"
            binding.tvSupervisorUpdated.text = supervisor.updatedAt ?: supervisor.updatedAt ?: "N/A"
            binding.tvSupervisorLastLogin.text = supervisor.lastLogin ?: supervisor.lastLogin ?: "N/A"

            binding.root.setOnClickListener { onClick(supervisor) }
        }
    }
}
