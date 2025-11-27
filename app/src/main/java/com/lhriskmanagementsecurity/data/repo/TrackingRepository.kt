package com.lhriskmanagementsecurity.data.repo

import com.lhriskmanagementsecurity.data.remote.TrackingApi
import com.lhriskmanagementsecurity.data.remote.model.FcmTokenRequest
import com.lhriskmanagementsecurity.data.remote.model.UpdateLocationRequest

class TrackingRepository(private val api: TrackingApi) {

    suspend fun updateLocation(lat: Double, lng: Double) =
        api.updateLocation(UpdateLocationRequest(lat, lng))

    suspend fun getCurrentStatus() = api.getCurrentStatus()

    suspend fun getAllSupervisors() = api.getAllSupervisors()

    suspend fun getSupervisorHistory(id: String, hoursBack: Int) =
        api.getSupervisorHistory(id, hoursBack)

    suspend fun registerFcmToken(token: String) =
        api.registerFcmToken(FcmTokenRequest(token))

    suspend fun testNotification() = api.testNotification()
}
