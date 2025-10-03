package com.lhriskmanagementsecurity

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.lhriskmanagementsecurity.Network.NetworkMonitor

class MyApplication : Application() {
    lateinit var networkMonitor: NetworkMonitor
        private set

    override fun onCreate() {
        super.onCreate()
        // initialize once with applicationContext
        networkMonitor = NetworkMonitor(this)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)

        //initializing token manager
        com.lhriskmanagementsecurity.auth.TokenManager.init(this)


    }
}
