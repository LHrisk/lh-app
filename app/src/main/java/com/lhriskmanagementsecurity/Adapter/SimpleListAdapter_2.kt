package com.lhriskmanagementsecurity.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.lhriskmanagementsecurity.databinding.ItemSimpleText2Binding

class SimpleListAdapter_2(private val items: List<String>) :
    RecyclerView.Adapter<SimpleListAdapter_2.ViewHolder>() {

    inner class ViewHolder(val binding: ItemSimpleText2Binding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSimpleText2Binding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.binding.tvText2.text = items[position]
    }
}
