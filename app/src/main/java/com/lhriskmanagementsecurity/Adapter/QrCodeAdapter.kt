package com.lhriskmanagementsecurity

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.lhriskmanagementsecurity.data.remote.model.QrCode
import java.io.File
import java.io.FileOutputStream

class QrCodeAdapter : ListAdapter<QrCode, QrCodeAdapter.QrCodeViewHolder>(QrCodeDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): QrCodeViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_qr_code, parent, false)
        return QrCodeViewHolder(view)
    }

    override fun onBindViewHolder(holder: QrCodeViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class QrCodeViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvQrId: TextView = itemView.findViewById(R.id.tvQrId)
        private val tvSitePost: TextView = itemView.findViewById(R.id.tvSitePost)
        private val tvCreatedAt: TextView = itemView.findViewById(R.id.tvCreatedAt)
        private val ivQr: ImageView = itemView.findViewById(R.id.ivQr)
        private val btnShare: Button = itemView.findViewById(R.id.btnShare)

        fun bind(qrCode: QrCode) {
            tvQrId.text = "QR ID: ${qrCode.qrId}"
            tvSitePost.text = "Site: ${qrCode.site} | Post: ${qrCode.post}"
            tvCreatedAt.text = "Created At: ${qrCode.createdAt}"

            // Defensive decoding
            val imageString = qrCode.qrImage?.trim()
            if (!imageString.isNullOrEmpty()) {
                try {
                    // Strip prefix safely
                    val base64Part = if (imageString.startsWith("data:image")) {
                        imageString.substringAfter("base64,", "")
                    } else imageString

                    // Decode
                    val cleanBase64 = base64Part.replace("\\s".toRegex(), "")
                    val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

                    if (bitmap != null) {
                        ivQr.visibility = View.VISIBLE
                        ivQr.setImageBitmap(bitmap)
                        btnShare.isEnabled = true
                        btnShare.setOnClickListener { shareQrWithDetails(itemView, qrCode, bitmap) }
                    } else {
                        ivQr.visibility = View.GONE
                        btnShare.isEnabled = false
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    ivQr.visibility = View.GONE
                    btnShare.isEnabled = false
                }
            } else {
                ivQr.visibility = View.GONE
                btnShare.isEnabled = false
            }
        }

        private fun shareQrWithDetails(view: View, qrCode: QrCode, bitmap: Bitmap) {
            val context = view.context
            try {
                // Save to external files directory (matches your file_paths.xml)
                val file = File(context.getExternalFilesDir(null), "qr_${qrCode.qrId}.png")
                FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }

                val uri = FileProvider.getUriForFile(
                    context,
                    context.packageName + ".fileprovider", // ✅ matches manifest
                    file
                )



                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(
                        Intent.EXTRA_TEXT,
                        """
                        📍 *Site:* ${qrCode.site}
                        🏷️ *Post:* ${qrCode.post}
                        🆔 *QR ID:* ${qrCode.qrId}
                        🕓 *Created At:* ${qrCode.createdAt}
                        """.trimIndent()
                    )
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                try {
                    intent.setPackage("com.whatsapp")
                    context.startActivity(intent)
                } catch (e: Exception) {
                    // fallback to generic share sheet
                    context.startActivity(Intent.createChooser(intent, "Share QR via"))
                }

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}

class QrCodeDiffCallback : DiffUtil.ItemCallback<QrCode>() {
    override fun areItemsTheSame(oldItem: QrCode, newItem: QrCode): Boolean = oldItem.qrId == newItem.qrId
    override fun areContentsTheSame(oldItem: QrCode, newItem: QrCode): Boolean = oldItem == newItem
}
