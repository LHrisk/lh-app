package com.lhriskmanagementsecurity

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.lhriskmanagementsecurity.data.remote.model.QrCode

class QrCodeAdapter : ListAdapter<QrCode, QrCodeAdapter.QrCodeViewHolder>(QrCodeDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): QrCodeViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_qr_code, parent, false)
        return QrCodeViewHolder(view)
    }

    override fun onBindViewHolder(holder: QrCodeViewHolder, position: Int) {
        val qrCode = getItem(position)
        holder.bind(qrCode)
    }

    class QrCodeViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvQrId: TextView = itemView.findViewById(R.id.tvQrId)
        private val tvSitePost: TextView = itemView.findViewById(R.id.tvSitePost)
        private val tvCreatedAt: TextView = itemView.findViewById(R.id.tvCreatedAt)

        fun bind(qrCode: QrCode) {
            tvQrId.text = "QR ID: ${qrCode.qrId}"
            tvSitePost.text = "Site: ${qrCode.site} | Post: ${qrCode.post}"
            tvCreatedAt.text = "Created At: ${qrCode.createdAt}"
        }
    }
}

class QrCodeDiffCallback : DiffUtil.ItemCallback<QrCode>() {
    override fun areItemsTheSame(oldItem: QrCode, newItem: QrCode): Boolean {
        return oldItem.qrId == newItem.qrId
    }

    override fun areContentsTheSame(oldItem: QrCode, newItem: QrCode): Boolean {
        return oldItem == newItem
    }
}