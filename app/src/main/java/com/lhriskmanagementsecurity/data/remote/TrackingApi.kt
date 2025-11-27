package com.lhriskmanagementsecurity.data.remote

import com.lhriskmanagementsecurity.data.remote.model.AllSupervisorsTrackingResponse
import com.lhriskmanagementsecurity.data.remote.model.CurrentStatusResponse
import com.lhriskmanagementsecurity.data.remote.model.FcmTokenRequest
import com.lhriskmanagementsecurity.data.remote.model.LocationRequest
import com.lhriskmanagementsecurity.data.remote.model.SupervisorHistoryResponse
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface TrackingApi {

    @POST("supervisor/tracking/admin/register-fcm-token")
    suspend fun registerFcmToken(
        @Body request: FcmTokenRequest
    ): Response<ResponseBody>

    @POST("supervisor/tracking/update-location")
    suspend fun updateLocation(
        @Body request: LocationRequest
    ): Response<ResponseBody>

    @GET("supervisor/tracking/current-status")
    suspend fun getCurrentStatus(): Response<CurrentStatusResponse>

    @GET("supervisor/tracking/admin/all-supervisors")
    suspend fun getAllSupervisorsTracking(): Response<AllSupervisorsTrackingResponse>

    @GET("supervisor/tracking/admin/supervisor/{supervisor_id}/history")
    suspend fun getSupervisorHistory(
        @Path("supervisor_id") supervisorId: String,
        @Query("hours_back") hoursBack: Int
    ): Response<SupervisorHistoryResponse>




}
