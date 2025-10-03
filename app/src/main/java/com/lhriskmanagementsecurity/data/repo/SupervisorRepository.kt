package com.lhriskmanagementsecurity.data.repo

import ChangePasswordRequest
import ChangePasswordResponse
import com.lhriskmanagementsecurity.data.remote.SupervisorApi
import com.lhriskmanagementsecurity.data.remote.model.AddBuildingRequest
import com.lhriskmanagementsecurity.data.remote.model.AddBuildingResponse
import com.lhriskmanagementsecurity.data.remote.model.AddGuardRequest
import com.lhriskmanagementsecurity.data.remote.model.AddGuardResponse
import com.lhriskmanagementsecurity.data.remote.model.GuardsResponse
import com.lhriskmanagementsecurity.data.remote.model.QrCodesResponse
import com.lhriskmanagementsecurity.data.remote.model.SitesResponse
import com.lhriskmanagementsecurity.data.remote.model.SupervisorDashboardResponse
import okhttp3.ResponseBody



class SupervisorRepository(
    private val api: SupervisorApi
) {

    sealed class Result {
        data class Success(val data: AddBuildingResponse) : Result()
        data class Error(val message: String) : Result()
    }

    suspend fun addBuilding(name: String): Result {
        return try {
            val res = api.addBuilding(AddBuildingRequest(buildingName = name))
            if (res.isSuccessful) {
                val body = res.body()
                if (body != null) {
                    Result.Success(body)
                } else {
                    Result.Error("Empty response from server")
                }
            } else {
                val error = res.errorBody()?.string().orEmpty()
                Result.Error(error.ifBlank { "Failed with HTTP ${res.code()}" })
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    sealed class DownloadResult {
        data class Success(val body: ResponseBody) : DownloadResult()
        data class Error(val message: String) : DownloadResult()
    }


    suspend fun generateExcelReport(daysBack: Int, buildingName: String?): DownloadResult {
        return try {
            val res = api.generateExcelReport(daysBack, buildingName)
            if (res.isSuccessful) {
                val body = res.body()
                if (body != null) {
                    DownloadResult.Success(body)
                } else {
                    DownloadResult.Error("Empty file received")
                }
            } else {
                val err = res.errorBody()?.string().orEmpty()
                DownloadResult.Error(err.ifBlank { "HTTP ${res.code()}" })
            }
        } catch (e: Exception) {
            DownloadResult.Error(e.message ?: "Network error")
        }
    }

    sealed class DashboardResult {
        data class Success(val data: SupervisorDashboardResponse) : DashboardResult()
        data class Error(val message: String) : DashboardResult()
    }

    suspend fun getSupervisorDashboard(): DashboardResult = try {
        val res = api.getSupervisorDashboard()
        if (res.isSuccessful) {
            res.body()?.let { DashboardResult.Success(it) } ?: DashboardResult.Error("Empty response")
        } else {
            DashboardResult.Error(res.errorBody()?.string().orEmpty().ifBlank { "HTTP ${res.code()}" })
        }
    } catch (e: Exception) {
        DashboardResult.Error(e.message ?: "Network error")
    }

    sealed class AddGuardResult {
        data class Success(val data: AddGuardResponse) : AddGuardResult()
        data class Error(val message: String) : AddGuardResult()
    }

    suspend fun addGuard(name: String, email: String, phone: String, password: String): AddGuardResult {
        return try {
            val res = api.addGuard(AddGuardRequest(name = name, email = email, phone=phone, password = password))
            if (res.isSuccessful) {
                res.body()?.let { AddGuardResult.Success(it) }
                    ?: AddGuardResult.Error("Empty response from server")
            } else {
                val err = res.errorBody()?.string().orEmpty()
                AddGuardResult.Error(err.ifBlank { "HTTP ${res.code()}" })
            }
        } catch (e: Exception) {
            AddGuardResult.Error(e.message ?: "Network error")
        }
    }

    // data/repo/SupervisorRepository.kt
    sealed class DeleteGuardResult {
        data class Success(val data: com.lhriskmanagementsecurity.data.remote.model.DeleteGuardResponse) : DeleteGuardResult()
        data class Error(val message: String) : DeleteGuardResult()
    }

    suspend fun deleteGuard(name: String, email: String, phone: String): DeleteGuardResult = try {
        val res = api.deleteGuard(name, email, phone)
        if (res.isSuccessful) {
            res.body()?.let { DeleteGuardResult.Success(it) }
                ?: DeleteGuardResult.Error("Empty response from server")
        } else {
            val err = res.errorBody()?.string().orEmpty()
            DeleteGuardResult.Error(err.ifBlank { "HTTP ${res.code()}" })
        }
    } catch (e: Exception) {
        DeleteGuardResult.Error(e.message ?: "Network error")
    }

    // data/repo/SupervisorRepository.kt
    sealed class CreateQrResult {
        data class Success(val body: okhttp3.ResponseBody) : CreateQrResult()
        data class Error(val message: String) : CreateQrResult()
    }

    suspend fun createQr(organization: String, site: String): CreateQrResult = try {
        val res = api.createQr(
            com.lhriskmanagementsecurity.data.remote.model.CreateQrRequest(
                site = organization,
                post_name = site
            )
        )
        if (res.isSuccessful) {
            res.body()?.let { CreateQrResult.Success(it) }
                ?: CreateQrResult.Error("Empty QR received")
        } else {
            val err = res.errorBody()?.string().orEmpty()
            CreateQrResult.Error(err.ifBlank { "HTTP ${res.code()}" })
        }
    } catch (e: Exception) {
        CreateQrResult.Error(e.message ?: "Network error")
    }


    sealed class SitesResult {
        data class Success(val data: SitesResponse) : SitesResult()
        data class Error(val message: String) : SitesResult()
    }

    suspend fun getSites(): SitesResult = try {
        val res = api.getSites()
        if (res.isSuccessful) {
            res.body()?.let { SitesResult.Success(it) } ?: SitesResult.Error("Empty response")
        } else {
            SitesResult.Error(res.errorBody()?.string().orEmpty().ifBlank { "HTTP ${res.code()}" })
        }
    } catch (e: Exception) {
        SitesResult.Error(e.message ?: "Network error")
    }

    sealed class GuardsResult {
        data class Success(val data: GuardsResponse) : GuardsResult()
        data class Error(val message: String) : GuardsResult()
    }

    suspend fun getGuards(): GuardsResult = try {
        val res = api.getGuards()
        if (res.isSuccessful) {
            res.body()?.let { GuardsResult.Success(it) } ?: GuardsResult.Error("Empty response")
        } else {
            GuardsResult.Error(res.errorBody()?.string().orEmpty().ifBlank { "HTTP ${res.code()}" })
        }
    } catch (e: Exception) {
        GuardsResult.Error(e.message ?: "Network error")
    }

    sealed class QrCodesResult {
        data class Success(val data: QrCodesResponse) : QrCodesResult()
        data class Error(val message: String) : QrCodesResult()
    }

    suspend fun getQrCodes(site: String): QrCodesResult = try {
        val res = api.getQrCodes(site)
        if (res.isSuccessful) {
            res.body()?.let { QrCodesResult.Success(it) } ?: QrCodesResult.Error("Empty response from server")
        } else {
            QrCodesResult.Error(res.errorBody()?.string().orEmpty().ifBlank { "HTTP ${res.code()}" })
        }
    } catch (e: Exception) {
        QrCodesResult.Error(e.message ?: "Network error")
    }

    sealed class ChangeGuardPasswordResult {
        data class Success(val data: ChangePasswordResponse) : ChangeGuardPasswordResult()
        data class Error(val message: String) : ChangeGuardPasswordResult()
    }

    suspend fun changeGuardPassword(
        email: String?, phone: String?, newPassword: String
    ): ChangeGuardPasswordResult = try {
        val res = api.changeGuardPassword(
            ChangePasswordRequest(
                userEmail = email,
                userPhone = phone,
                newPassword = newPassword
            )
        )
        if (res.isSuccessful) {
            res.body()?.let { ChangeGuardPasswordResult.Success(it) }
                ?: ChangeGuardPasswordResult.Error("Empty response")
        } else {
            ChangeGuardPasswordResult.Error(
                res.errorBody()?.string().orEmpty().ifBlank { "HTTP ${res.code()}" }
            )
        }
    } catch (e: Exception) {
        ChangeGuardPasswordResult.Error(e.message ?: "Network error")
    }

}
