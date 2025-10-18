package com.lhriskmanagementsecurity.data.remote

import ChangePasswordRequest
import ChangePasswordResponse
import com.lhriskmanagementsecurity.data.remote.model.AddSupervisorRequest
import com.lhriskmanagementsecurity.data.remote.model.AddSupervisorResponse
import com.lhriskmanagementsecurity.data.remote.model.AdminDashboardResponse
import com.lhriskmanagementsecurity.data.remote.model.CreateQrRequest
import com.lhriskmanagementsecurity.data.remote.model.DeleteSupervisorResponse
import com.lhriskmanagementsecurity.data.remote.model.GetSupervisorsResponse
import com.lhriskmanagementsecurity.data.remote.model.QrCodesResponse
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query
import retrofit2.http.Streaming

interface AdminApi {

    // Dashboard stats + recent activity
    @GET("admin/dashboard")
    suspend fun getAdminDashboard(): Response<AdminDashboardResponse>

    // (Already added earlier) Area-wise report download
    @GET("admin/excel/area-wise-reports")
    suspend fun downloadAreaWiseReport(
        @Query("days_back") daysBack: Int,
        @Query("area") area: String? = null,
        @Query("site") site: String? = null // Updated from building_name
    ): Response<ResponseBody>

    // NEW: Add Supervisor
    @POST("admin/add-supervisor")
    suspend fun addSupervisor(
        @Body body: AddSupervisorRequest
    ): Response<AddSupervisorResponse>

    // data/remote/AdminApi.kt
    @DELETE("admin/delete-supervisor")
    suspend fun deleteSupervisor(
        @Query("name") name: String,
        @Query("email") email: String? = null, // Email is now optional
        @Query("area") area: String,
        @Query("phone") phone: String? = null // Add new phone parameter
    ): Response<DeleteSupervisorResponse>

    // NEW: Get Supervisors endpoint
    @GET("admin/supervisors")
    suspend fun getSupervisors(
        @Query("area_city") areaCity: String? = null
    ): Response<GetSupervisorsResponse>

    @PUT("admin/change-supervisor-password")
    suspend fun changeSupervisorPassword(
        @Body body: ChangePasswordRequest
    ): Response<ChangePasswordResponse>

    @GET("admin/qr/list")
    suspend fun getQrCodes(
        @Query("site") site: String? = null
    ): Response<QrCodesResponse>


    @POST("admin/qr/create")
    @Streaming
    suspend fun createAdminQr(
        @Body body: CreateQrRequest
    ): Response<ResponseBody>

}