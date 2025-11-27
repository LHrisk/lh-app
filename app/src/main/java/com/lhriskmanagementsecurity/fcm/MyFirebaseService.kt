package com.lhriskmanagementsecurity.fcm

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.lhriskmanagementsecurity.ViewModal.TrackingViewModel
import com.lhriskmanagementsecurity.ViewModal.TrackingViewModelFactory
import com.lhriskmanagementsecurity.data.remote.ApiClient
import com.lhriskmanagementsecurity.data.remote.TrackingApi
import com.lhriskmanagementsecurity.data.repo.TrackingRepository
import com.lhriskmanagementsecurity.auth.TokenManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MyFirebaseService : FirebaseMessagingService() {

    private val trackingVM by lazy {
        TrackingViewModelFactory(
            TrackingRepository(ApiClient.create(TrackingApi::class.java))
        ).create(TrackingViewModel::class.java)
    }

    override fun onNewToken(token: String) {
        Log.d("FCM", "New token generated: $token")

        TokenManager.saveFcmToken(token)

        // Send to server only if user logged in
        val auth = TokenManager.getAccessToken()
        if (!auth.isNullOrBlank()) {
            uploadToken(token)
        }
    }

    private fun uploadToken(token: String) {
        CoroutineScope(Dispatchers.IO).launch {
            trackingVM.registerFcmToken(token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        Log.d("FCM", "Message received: ${message.data}")
    }
}
