package com.lhriskmanagementsecurity.Network

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetDialog
import androidx.fragment.app.FragmentActivity
import com.lhriskmanagementsecurity.R

class NoInternetDialog(
    private val activity: FragmentActivity,
    private val onRetry: (() -> Unit)? = null
) {
    private var dialog: BottomSheetDialog? = null

    fun show() {
        if (dialog?.isShowing == true) return

        dialog = BottomSheetDialog(activity).apply {
            val view = LayoutInflater.from(activity)
                .inflate(R.layout.dialog_no_internet, null as ViewGroup?)
            setContentView(view)

            view.findViewById<TextView>(R.id.tvTitle)?.text = "No Internet Connection"
            view.findViewById<TextView>(R.id.tvMessage)?.text =
                "Please connect to Wi-Fi or Mobile Data to continue."

            view.findViewById<Button>(R.id.btnInternetPanel)?.setOnClickListener {
                openInternetPanel()
            }
            view.findViewById<Button>(R.id.btnRetry)?.setOnClickListener {
                onRetry?.invoke()
            }

            setCancelable(false)
            show()
        }
    }

    fun dismiss() {
        dialog?.dismiss()
        dialog = null
    }

    private fun openInternetPanel() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // Nice unified panel on Android 10+
                val intent = Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                activity.startActivity(intent)
            } else {
                // Fall back for older versions
                activity.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
            }
        } catch (_: ActivityNotFoundException) {
            activity.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
        }
    }
}
