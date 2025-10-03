package com.lhriskmanagementsecurity.data.remote

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface GuardApi {
    // As per your spec: params passed as query
    @POST("guard/scan")
    suspend fun scan(
        @Query("qr_id") qrId: String,
        @Query("device_lat") deviceLat: Double,
        @Query("device_lng") deviceLng: Double
    ): Response<Unit>
}
