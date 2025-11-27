package com.lhriskmanagementsecurity.data.remote

import com.lhriskmanagementsecurity.data.remote.model.*
import retrofit2.http.*

interface TrackingApi {

    @POST("/supervisor/tracking/update-location")
    suspend fun updateLocation(
        @Body body: UpdateLocationRequest
    ): UpdateLocationResponse

    @GET("/supervisor/tracking/current-status")
    suspend fun getCurrentStatus(): CurrentStatusResponse

    @GET("/supervisor/tracking/admin/all-supervisors")
    suspend fun getAllSupervisors(): AllSupervisorsResponse

    @GET("/supervisor/tracking/admin/supervisor/{supervisor_id}/history")
    suspend fun getSupervisorHistory(
        @Path("supervisor_id") supervisorId: String,
        @Query("hours_back") hoursBack: Int
    ): SupervisorHistoryResponse

    @POST("/supervisor/tracking/admin/register-fcm-token")
    suspend fun registerFcmToken(
        @Body body: FcmTokenRequest
    ): BasicResponse

    @POST("/supervisor/tracking/admin/test-notification")
    suspend fun testNotification(): BasicResponse
}
