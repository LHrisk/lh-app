package com.lhriskmanagementsecurity.Network

import android.app.Application

class App : Application() {
    lateinit var networkMonitor: NetworkMonitor
        private set

    override fun onCreate() {
        super.onCreate()
        networkMonitor = NetworkMonitor(this)
    }
}
