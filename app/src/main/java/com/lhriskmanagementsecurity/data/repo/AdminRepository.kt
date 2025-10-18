package com.lhriskmanagementsecurity.data.repo

import ChangePasswordRequest
import ChangePasswordResponse
import com.lhriskmanagementsecurity.data.remote.AdminApi
import com.lhriskmanagementsecurity.data.remote.model.AdminDashboardResponse
import com.lhriskmanagementsecurity.data.remote.model.AddSupervisorRequest
import com.lhriskmanagementsecurity.data.remote.model.AddSupervisorResponse
import com.lhriskmanagementsecurity.data.remote.model.CreateQrRequest
import com.lhriskmanagementsecurity.data.remote.model.DeleteSupervisorResponse
import com.lhriskmanagementsecurity.data.remote.model.GetSupervisorsResponse
import com.lhriskmanagementsecurity.data.remote.model.QrCodesResponse
import okhttp3.ResponseBody

class AdminRepository(
    private val api: AdminApi
) {
    // ---- Reports (existing) ----
    sealed class DownloadResult {
        data class Success(val body: ResponseBody) : DownloadResult()
        data class Error(val message: String) : DownloadResult()
    }

    suspend fun downloadAreaWiseReport(
        daysBack: Int, area: String?, site: String? // Updated from buildingName
    ): DownloadResult = try {
        val res = api.downloadAreaWiseReport(daysBack, area, site)
        if (res.isSuccessful) {
            res.body()?.let { DownloadResult.Success(it) } ?: DownloadResult.Error("Empty file received")
        } else {
            DownloadResult.Error(res.errorBody()?.string().orEmpty().ifBlank { "HTTP ${res.code()}" })
        }
    } catch (e: Exception) {
        DownloadResult.Error(e.message ?: "Network error")
    }

    // ---- Dashboard (existing) ----
    sealed class DashboardResult {
        data class Success(val data: AdminDashboardResponse) : DashboardResult()
        data class Error(val message: String) : DashboardResult()
    }

    suspend fun getAdminDashboard(): DashboardResult = try {
        val res = api.getAdminDashboard()
        if (res.isSuccessful) {
            res.body()?.let { DashboardResult.Success(it) } ?: DashboardResult.Error("Empty response")
        } else {
            DashboardResult.Error(res.errorBody()?.string().orEmpty().ifBlank { "HTTP ${res.code()}" })
        }
    } catch (e: Exception) {
        DashboardResult.Error(e.message ?: "Network error")
    }

    // ---- Add Supervisor (NEW) ----
    sealed class AddSupervisorResult {
        data class Success(val data: AddSupervisorResponse) : AddSupervisorResult()
        data class Error(val message: String) : AddSupervisorResult()
    }

    suspend fun addSupervisor(
        name: String,
        email: String? = null,
        password: String,
        areaCity: String,
        phone: String? = null // Add new phone parameter
    ): AddSupervisorResult = try {
        val res = api.addSupervisor(AddSupervisorRequest(name, email, password, areaCity, phone))
        if (res.isSuccessful) {
            res.body()?.let { AddSupervisorResult.Success(it) }
                ?: AddSupervisorResult.Error("Empty response")
        } else {
            AddSupervisorResult.Error(res.errorBody()?.string().orEmpty().ifBlank { "HTTP ${res.code()}" })
        }
    } catch (e: Exception) {
        AddSupervisorResult.Error(e.message ?: "Network error")
    }

    // data/repo/AdminRepository.kt
    sealed class DeleteSupervisorResult {
        data class Success(val data: DeleteSupervisorResponse) : DeleteSupervisorResult()
        data class Error(val message: String) : DeleteSupervisorResult()
    }

    suspend fun deleteSupervisor(name: String, email: String?, area: String, phone: String? = null): DeleteSupervisorResult = try {
        val res = api.deleteSupervisor(name, email, area, phone)
        if (res.isSuccessful) {
            res.body()?.let { DeleteSupervisorResult.Success(it) }
                ?: DeleteSupervisorResult.Error("Empty response from server")
        } else {
            val err = res.errorBody()?.string().orEmpty()
            DeleteSupervisorResult.Error(err.ifBlank { "HTTP ${res.code()}" })
        }
    } catch (e: Exception) {
        DeleteSupervisorResult.Error(e.message ?: "Network error")
    }

    // NEW: Get Supervisors
    sealed class GetSupervisorsResult {
        data class Success(val data: GetSupervisorsResponse) : GetSupervisorsResult()
        data class Error(val message: String) : GetSupervisorsResult()
    }

    suspend fun getSupervisors(areaCity: String? = null): GetSupervisorsResult = try {
        val res = api.getSupervisors(areaCity)
        if (res.isSuccessful) {
            res.body()?.let { GetSupervisorsResult.Success(it) }
                ?: GetSupervisorsResult.Error("Empty response from server")
        } else {
            val err = res.errorBody()?.string().orEmpty()
            GetSupervisorsResult.Error(err.ifBlank { "HTTP ${res.code()}" })
        }
    } catch (e: Exception) {
        GetSupervisorsResult.Error(e.message ?: "Network error")
    }

    sealed class ChangeSupervisorPasswordResult {
        data class Success(val data: ChangePasswordResponse) : ChangeSupervisorPasswordResult()
        data class Error(val message: String) : ChangeSupervisorPasswordResult()
    }

    suspend fun changeSupervisorPassword(
        email: String?, phone: String?, newPassword: String
    ): ChangeSupervisorPasswordResult = try {
        val res = api.changeSupervisorPassword(ChangePasswordRequest(email, phone, newPassword))
        if (res.isSuccessful) {
            res.body()?.let { ChangeSupervisorPasswordResult.Success(it) }
                ?: ChangeSupervisorPasswordResult.Error("Empty response")
        } else {
            ChangeSupervisorPasswordResult.Error(
                res.errorBody()?.string().orEmpty().ifBlank { "HTTP ${res.code()}" }
            )
        }
    } catch (e: Exception) {
        ChangeSupervisorPasswordResult.Error(e.message ?: "Network error")
    }

    // ---- QR List ----
    sealed class GetQrCodesResult {
        data class Success(val data: QrCodesResponse) : GetQrCodesResult()
        data class Error(val message: String) : GetQrCodesResult()
    }

    suspend fun getQrCodes(site: String? = null): GetQrCodesResult = try {
        val res = api.getQrCodes(site)
        if (res.isSuccessful) {
            res.body()?.let { GetQrCodesResult.Success(it) } ?: GetQrCodesResult.Error("Empty response")
        } else {
            val err = res.errorBody()?.string().orEmpty()
            GetQrCodesResult.Error(err.ifBlank { "HTTP ${res.code()}" })
        }
    } catch (e: Exception) {
        GetQrCodesResult.Error(e.message ?: "Network error")
    }

    sealed class CreateQrResult {
        data class Success(val body: ResponseBody) : CreateQrResult()
        data class Error(val message: String) : CreateQrResult()
    }

    suspend fun createAdminQr(site: String, postName: String): CreateQrResult = try {
        val res = api.createAdminQr(CreateQrRequest(site = site, post_name = postName))
        if (res.isSuccessful) {
            res.body()?.let { CreateQrResult.Success(it) } ?: CreateQrResult.Error("Empty file returned")
        } else {
            CreateQrResult.Error(res.errorBody()?.string().orEmpty().ifBlank { "HTTP ${res.code()}" })
        }
    } catch (e: Exception) {
        CreateQrResult.Error(e.message ?: "Network error")
    }
}