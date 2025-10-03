package com.lhriskmanagementsecurity.data.remote

import ChangePasswordRequest
import ChangePasswordResponse
import com.lhriskmanagementsecurity.data.remote.model.AddBuildingRequest
import com.lhriskmanagementsecurity.data.remote.model.AddBuildingResponse
import com.lhriskmanagementsecurity.data.remote.model.AddGuardRequest
import com.lhriskmanagementsecurity.data.remote.model.AddGuardResponse
import com.lhriskmanagementsecurity.data.remote.model.GuardsResponse
import com.lhriskmanagementsecurity.data.remote.model.QrCodesResponse
import com.lhriskmanagementsecurity.data.remote.model.SitesResponse
import com.lhriskmanagementsecurity.data.remote.model.SupervisorDashboardResponse
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query
import retrofit2.http.Streaming

interface SupervisorApi {

    @POST("supervisor/site/add")
    suspend fun addBuilding(
        @Body body: AddBuildingRequest
    ): Response<AddBuildingResponse>

    @GET("supervisor/sites")
    suspend fun getSites(): Response<SitesResponse>

    @GET("supervisor/guards")
    suspend fun getGuards(): Response<GuardsResponse>

    @POST("supervisor/generate-excel-report")
    suspend fun generateExcelReport(
        @Query("days_back") daysBack: Int,
        @Query("building_name") buildingName: String? = null
    ): Response<ResponseBody>

    @GET("supervisor/dashboard")
    suspend fun getSupervisorDashboard(): Response<SupervisorDashboardResponse>

    @POST("supervisor/add-guard")
    suspend fun addGuard(@Body body: AddGuardRequest): Response<AddGuardResponse>

    // data/remote/SupervisorApi.kt
    @DELETE("supervisor/delete-guard")
    suspend fun deleteGuard(
        @Query("name") name: String,
        @Query("email") email: String,
        @Query("phone") phone: String,
    ): Response<com.lhriskmanagementsecurity.data.remote.model.DeleteGuardResponse>

    @POST("qr/create")
    @Streaming
    suspend fun createQr(
        @Body body: com.lhriskmanagementsecurity.data.remote.model.CreateQrRequest
    ): Response<ResponseBody>

    @GET("qr/list")
    suspend fun getQrCodes(@Query("site") site: String): Response<QrCodesResponse>

    @PUT("supervisor/change-guard-password")
    suspend fun changeGuardPassword(
        @Body body: ChangePasswordRequest
    ): Response<ChangePasswordResponse>

}
