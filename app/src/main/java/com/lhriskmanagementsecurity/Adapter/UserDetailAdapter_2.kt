package com.lhriskmanagementsecurity.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.lhriskmanagementsecurity.data.remote.model.User
import com.lhriskmanagementsecurity.databinding.ItemUserDetail2Binding

class UserDetailAdapter_2(private val users: List<User>) :
    RecyclerView.Adapter<UserDetailAdapter_2.ViewHolder>() {

    inner class ViewHolder(val binding: ItemUserDetail2Binding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemUserDetail2Binding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun getItemCount() = users.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val user = users[position]
        with(holder.binding) {
            tvName2.text = user.name
            tvContact2.text = "Contact: ${user.contact}"
            tvRole2.text = "Role: ${user.role}"
            tvArea2.text = "Area: ${user.area}"
        }
    }
}
