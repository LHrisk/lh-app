package com.lhriskmanagementsecurity.data.repo

import com.lhriskmanagementsecurity.data.remote.TrackingApi
import com.lhriskmanagementsecurity.data.remote.model.AllSupervisorsTrackingResponse
import com.lhriskmanagementsecurity.data.remote.model.CurrentStatusResponse
import com.lhriskmanagementsecurity.data.remote.model.FcmTokenRequest
import com.lhriskmanagementsecurity.data.remote.model.LocationRequest
import com.lhriskmanagementsecurity.data.remote.model.SupervisorHistoryResponse
import okhttp3.ResponseBody
import retrofit2.Response

class TrackingRepository(private val api: TrackingApi) {

    suspend fun registerFcmToken(token: String): Response<ResponseBody> {
        return api.registerFcmToken(FcmTokenRequest(token))
    }

    suspend fun updateLocation(lat: Double, lng: Double): Response<ResponseBody> {
        return api.updateLocation(LocationRequest(lat, lng))
    }

    suspend fun getCurrentStatus(): Response<CurrentStatusResponse> {
        return api.getCurrentStatus()
    }

    suspend fun getAllSupervisorsTracking(): Response<AllSupervisorsTrackingResponse> {
        return api.getAllSupervisorsTracking()
    }

    suspend fun getSupervisorHistory(
        supervisorId: String,
        hoursBack: Int
    ): Response<SupervisorHistoryResponse> {
        return api.getSupervisorHistory(supervisorId, hoursBack)
    }






}
