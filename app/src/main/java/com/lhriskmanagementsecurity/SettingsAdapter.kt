package com.lhriskmanagementsecurity

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class SettingsAdapter(
    private val context: Context,
    private var list: ArrayList<SettingsItem>,
    private val itemClickListener: (SettingsItem) -> Unit
) : RecyclerView.Adapter<SettingsAdapter.MyViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MyViewHolder {
        val inflater = LayoutInflater.from(context)
        val itemView = inflater.inflate(R.layout.single_item_settings, parent, false)
        return MyViewHolder(itemView)
    }

    override fun getItemCount(): Int {
        return list.size
    }

    override fun onBindViewHolder(holder: MyViewHolder, position: Int) {
        val data = list[position]
        holder.img.setImageDrawable(data.settingsImg)
        holder.name.text = data.name

        holder.itemView.setOnClickListener {
            itemClickListener(data)
        }
    }

    class MyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val img: ImageView = itemView.findViewById(R.id.settingsImg)
        val name: TextView = itemView.findViewById(R.id.settingsName)
    }
}
