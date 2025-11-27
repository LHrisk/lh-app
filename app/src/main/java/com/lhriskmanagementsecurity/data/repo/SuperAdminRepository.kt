package com.lhriskmanagementsecurity.data.repo

import ChangePasswordRequest
import WeatherForecastRequest
import WeatherForecastResponse
import com.lhriskmanagementsecurity.data.remote.AddAdminRequest
import okhttp3.ResponseBody

import com.lhriskmanagementsecurity.data.remote.model.SiteIntelligenceResponse
import com.lhriskmanagementsecurity.data.remote.SuperAdminApi
import com.lhriskmanagementsecurity.data.remote.model.ChangePasswordFinalRequest
import com.lhriskmanagementsecurity.data.remote.model.SuperAdminDashboardResponse

class SuperAdminRepository(private val api: SuperAdminApi) {

    suspend fun getStateAdmins() = api.getStateAdmins()

    suspend fun downloadAreaWiseReport(
        daysBack: Int,
        area: String?,
        site: String?
    ): ResponseBody = api.downloadAreaWiseReport(daysBack, area, site)

    suspend fun addAdmin(body: AddAdminRequest) = api.addAdmin(body)

    suspend fun deleteAdmin(name: String, email: String?, phone: String?) =
        api.deleteAdmin(name, email, phone)

    suspend fun changeUserPassword(body: ChangePasswordRequest) =
        api.changeUserPassword(body)

    suspend fun requestPasswordChangeOtp() = api.requestPasswordChangeOtp()
    suspend fun changePassword(body: ChangePasswordFinalRequest) = api.changePassword(body)

    suspend fun getDashboardData(): SuperAdminDashboardResponse {
        return api.getDashboardData()
    }


    suspend fun getWeatherForecast(
        siteName: String,
        location: String,
        date: String
    ): WeatherForecastResponse {
        val body = WeatherForecastRequest(siteName, location, date)
        return api.getWeatherForecast(body)
    }

    suspend fun fetchSiteIntelligence(site: String, location: String): SiteIntelligenceResponse {
        return api.fetchSiteIntelligence(mapOf("site_name" to site, "location" to location))
    }


}
