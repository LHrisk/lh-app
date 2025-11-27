package com.lhriskmanagementsecurity.data.remote

import ChangePasswordRequest
import ChangePasswordResponse
import WeatherForecastRequest
import WeatherForecastResponse
import com.lhriskmanagementsecurity.data.remote.model.ChangePasswordFinalRequest
import com.lhriskmanagementsecurity.data.remote.model.ChangePasswordFinalResponse
import com.lhriskmanagementsecurity.data.remote.model.RequestOtpResponse
import com.lhriskmanagementsecurity.data.remote.model.SiteIntelligenceResponse
import com.lhriskmanagementsecurity.data.remote.model.SuperAdminDashboardResponse
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query

interface SuperAdminApi {

    @GET("super-admin/state-admins")
    suspend fun getStateAdmins(): StateAdminResponse

    @GET("super-admin/excel/area-wise-reports")
    suspend fun downloadAreaWiseReport(
        @Query("days_back") daysBack: Int = 7,
        @Query("area") area: String? = null,
        @Query("site") site: String? = null
    ): ResponseBody


    @POST("super-admin/add-admin")
    suspend fun addAdmin(@Body body: AddAdminRequest): AddAdminResponse

    @DELETE("super-admin/delete-admin")
    suspend fun deleteAdmin(
        @Query("name") name: String,
        @Query("email") email: String?,
        @Query("phone") phone: String?
    ): DeleteAdminResponse

    @PUT("super-admin/change-user-password")
    suspend fun changeUserPassword(@Body body: ChangePasswordRequest): ChangePasswordResponse

    @POST("super-admin/request-password-change-otp")
    suspend fun requestPasswordChangeOtp(): RequestOtpResponse

    @PUT("super-admin/change-password")
    suspend fun changePassword(@Body body: ChangePasswordFinalRequest): ChangePasswordFinalResponse

    @GET("super-admin/dashboard")
    suspend fun getDashboardData(): SuperAdminDashboardResponse

    @POST("super-admin/weather-forecast")
    suspend fun getWeatherForecast(
        @Body body: WeatherForecastRequest
    ): WeatherForecastResponse

    @POST("/super-admin/site-news-intelligence")
    suspend fun fetchSiteIntelligence(@Body params: Map<String, String>): SiteIntelligenceResponse


}
