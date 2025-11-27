package com.lhriskmanagementsecurity.viewmodel

import ChangePasswordRequest
import WeatherForecastResponse
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lhriskmanagementsecurity.data.remote.AddAdminRequest
import com.lhriskmanagementsecurity.data.remote.AdminInfo
import com.lhriskmanagementsecurity.data.remote.StateAdmin
import com.lhriskmanagementsecurity.data.remote.model.ChangePasswordFinalRequest
import com.lhriskmanagementsecurity.data.remote.model.SiteIntelligenceResponse
import com.lhriskmanagementsecurity.data.remote.model.SuperAdminDashboardResponse
import com.lhriskmanagementsecurity.data.repo.SuperAdminRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.ResponseBody
import java.io.File
import java.io.FileOutputStream

class SuperAdminViewModel(private val repo: SuperAdminRepository) : ViewModel() {

    private val _admins = MutableStateFlow<List<StateAdmin>>(emptyList())
    val admins: StateFlow<List<StateAdmin>> = _admins

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    private val _dashboard = MutableStateFlow<SuperAdminDashboardResponse?>(null)
    val dashboard: StateFlow<SuperAdminDashboardResponse?> = _dashboard

    private val _loadingDashboard = MutableStateFlow(false)
    val loadingDashboard: StateFlow<Boolean> = _loadingDashboard

    fun fetchDashboardData() {
        viewModelScope.launch {
            _loadingDashboard.value = true
            try {
                val response = repo.getDashboardData()
                _dashboard.value = response
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _loadingDashboard.value = false
            }
        }
    }

    // Excel download state
    sealed class DownloadState {
        object Idle : DownloadState()
        object Loading : DownloadState()
        data class Success(val uri: Uri, val fileName: String) : DownloadState()
        data class Error(val message: String) : DownloadState()
    }

    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState

    fun fetchStateAdmins() {
        viewModelScope.launch {
            try {
                _loading.value = true
                val response = repo.getStateAdmins()
                _admins.value = response.admins
            } catch (e: Exception) {
                e.printStackTrace()
                _admins.value = emptyList()
            } finally {
                _loading.value = false
            }
        }
    }

    fun fetchAreaWiseReport(context: Context, daysBack: Int, area: String?, site: String?) {
        viewModelScope.launch {
            try {
                _downloadState.value = DownloadState.Loading
                val body = repo.downloadAreaWiseReport(daysBack, area, site)
                val (uri, fileName) = saveExcelToDownloads(context, body, "area_report.xlsx")
                if (uri != null && fileName != null) {
                    _downloadState.value = DownloadState.Success(uri, fileName)
                } else {
                    _downloadState.value = DownloadState.Error("Failed to save file")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _downloadState.value = DownloadState.Error("Failed to download report")
            }
        }
    }

    fun resetDownloadState() {
        _downloadState.value = DownloadState.Idle
    }

    /** Save to Downloads; return content uri + final name */
    private fun saveExcelToDownloads(
        context: Context,
        body: ResponseBody,
        suggestedFileName: String
    ): Pair<Uri?, String?> {
        val mime = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        val fileName =
            if (suggestedFileName.endsWith(".xlsx", true)) suggestedFileName else "$suggestedFileName.xlsx"

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return Pair(null, null)
                resolver.openOutputStream(uri)?.use { out -> body.byteStream().copyTo(out) }
                values.clear(); values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                Pair(uri, fileName)
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                if (dir?.exists() == false) dir.mkdirs()
                val file = File(dir, fileName)
                FileOutputStream(file).use { out -> body.byteStream().copyTo(out) }
                val authority = "${context.packageName}.fileprovider"
                val uri = FileProvider.getUriForFile(context, authority, file)
                Pair(uri, fileName)
            }
        } catch (_: Exception) {
            Pair(null, null)
        }
    }

    sealed class AddAdminState {
        object Idle : AddAdminState()
        object Loading : AddAdminState()
        data class Success(val message: String, val admin: AdminInfo) : AddAdminState()
        data class Error(val message: String) : AddAdminState()
    }

    private val _addAdminState = MutableStateFlow<AddAdminState>(AddAdminState.Idle)
    val addAdminState: StateFlow<AddAdminState> = _addAdminState

    fun addAdmin(body: AddAdminRequest) {
        viewModelScope.launch {
            try {
                _addAdminState.value = AddAdminState.Loading
                val res = repo.addAdmin(body)
                _addAdminState.value = AddAdminState.Success(res.message, res.admin)
            } catch (e: Exception) {
                e.printStackTrace()
                _addAdminState.value = AddAdminState.Error("Failed to add state admin")
            }
        }
    }

    fun resetAddAdminState() {
        _addAdminState.value = AddAdminState.Idle
    }

    // Delete Admin State
    sealed class DeleteAdminState {
        object Idle : DeleteAdminState()
        object Loading : DeleteAdminState()
        data class Success(
            val message: String,
            val deletedBy: String,
            val contactUsed: String
        ) : DeleteAdminState()

        data class Error(val message: String) : DeleteAdminState()
    }

    private val _deleteAdminState = MutableStateFlow<DeleteAdminState>(DeleteAdminState.Idle)
    val deleteAdminState: StateFlow<DeleteAdminState> = _deleteAdminState

    fun deleteAdmin(name: String, email: String?, phone: String?) {
        viewModelScope.launch {
            try {
                _deleteAdminState.value = DeleteAdminState.Loading
                val res = repo.deleteAdmin(name, email, phone)
                _deleteAdminState.value = DeleteAdminState.Success(
                    message = res.message,
                    deletedBy = res.deleted_by,
                    contactUsed = res.contact_used
                )
            } catch (e: Exception) {
                e.printStackTrace()
                _deleteAdminState.value = DeleteAdminState.Error("Failed to delete state admin")
            }
        }
    }

    fun resetDeleteAdminState() {
        _deleteAdminState.value = DeleteAdminState.Idle
    }


    sealed class ChangePasswordState {
        object Idle : ChangePasswordState()
        object Loading : ChangePasswordState()
        data class Success(val message: String) : ChangePasswordState()
        data class Error(val message: String) : ChangePasswordState()
    }

    private val _changePasswordState = MutableStateFlow<ChangePasswordState>(ChangePasswordState.Idle)
    val changePasswordState: StateFlow<ChangePasswordState> = _changePasswordState

    fun changeUserPassword(body: ChangePasswordRequest) {
        viewModelScope.launch {
            try {
                _changePasswordState.value = ChangePasswordState.Loading
                val res = repo.changeUserPassword(body)
                _changePasswordState.value = ChangePasswordState.Success(res.message)
            } catch (e: Exception) {
                e.printStackTrace()
                _changePasswordState.value = ChangePasswordState.Error("Failed to change password")
            }
        }
    }

    fun resetChangePasswordState() {
        _changePasswordState.value = ChangePasswordState.Idle
    }

    // OTP Request
    sealed class RequestOtpState {
        object Idle : RequestOtpState()
        object Loading : RequestOtpState()
        data class Success(val message: String) : RequestOtpState()
        data class Error(val message: String) : RequestOtpState()
    }

    private val _requestOtpState = MutableStateFlow<RequestOtpState>(RequestOtpState.Idle)
    val requestOtpState: StateFlow<RequestOtpState> = _requestOtpState

    fun requestPasswordChangeOtp() {
        viewModelScope.launch {
            try {
                _requestOtpState.value = RequestOtpState.Loading
                val res = repo.requestPasswordChangeOtp()
                _requestOtpState.value = RequestOtpState.Success(res.message)
            } catch (e: Exception) {
                e.printStackTrace()
                _requestOtpState.value = RequestOtpState.Error("Failed to send OTP")
            }
        }
    }

    fun resetRequestOtpState() {
        _requestOtpState.value = RequestOtpState.Idle
    }

    // Final Change Password
    sealed class FinalChangePasswordState {
        object Idle : FinalChangePasswordState()
        object Loading : FinalChangePasswordState()
        data class Success(val message: String) : FinalChangePasswordState()
        data class Error(val message: String) : FinalChangePasswordState()
    }

    private val _finalChangePasswordState =
        MutableStateFlow<FinalChangePasswordState>(FinalChangePasswordState.Idle)
    val finalChangePasswordState: StateFlow<FinalChangePasswordState> = _finalChangePasswordState

    fun changePassword(otp: String, newPassword: String) {
        viewModelScope.launch {
            try {
                _finalChangePasswordState.value = FinalChangePasswordState.Loading
                val res = repo.changePassword(ChangePasswordFinalRequest(otp, newPassword))
                _finalChangePasswordState.value = FinalChangePasswordState.Success(res.message)
            } catch (e: Exception) {
                e.printStackTrace()
                _finalChangePasswordState.value = FinalChangePasswordState.Error("Failed to change password")
            }
        }
    }

    fun resetFinalChangePasswordState() {
        _finalChangePasswordState.value = FinalChangePasswordState.Idle
    }

    sealed class WeatherForecastState {
        object Idle : WeatherForecastState()
        object Loading : WeatherForecastState()
        data class Success(val data: WeatherForecastResponse) : WeatherForecastState()
        data class Error(val message: String) : WeatherForecastState()
    }

    private val _weatherForecastState = MutableStateFlow<WeatherForecastState>(WeatherForecastState.Idle)
    val weatherForecastState: StateFlow<WeatherForecastState> = _weatherForecastState

    fun fetchWeatherForecast(site: String, location: String, date: String) {
        viewModelScope.launch {
            _weatherForecastState.value = WeatherForecastState.Loading
            try {
                val response = repo.getWeatherForecast(site, location, date)
                _weatherForecastState.value = WeatherForecastState.Success(response)
            } catch (e: Exception) {
                e.printStackTrace()
                _weatherForecastState.value = WeatherForecastState.Error("Failed to get forecast")
            }
        }
    }

    fun resetWeatherForecastState() {
        _weatherForecastState.value = WeatherForecastState.Idle
    }

    sealed class SiteIntelligenceState {
        object Idle : SiteIntelligenceState()
        object Loading : SiteIntelligenceState()
        data class Success(val data: SiteIntelligenceResponse) : SiteIntelligenceState()
        data class Error(val message: String) : SiteIntelligenceState()
    }

    private val _siteIntelligenceState = MutableStateFlow<SiteIntelligenceState>(SiteIntelligenceState.Idle)
    val siteIntelligenceState = _siteIntelligenceState.asStateFlow()

    fun fetchSiteNewsIntelligence(site: String, location: String) {
        viewModelScope.launch {
            try {
                _siteIntelligenceState.value = SiteIntelligenceState.Loading
                val response = repo.fetchSiteIntelligence(site, location)
                _siteIntelligenceState.value = SiteIntelligenceState.Success(response)
            } catch (e: Exception) {
                _siteIntelligenceState.value = SiteIntelligenceState.Error(e.message ?: "Error fetching intelligence")
            }
        }
    }

    fun resetSiteIntelligenceState() {
        _siteIntelligenceState.value = SiteIntelligenceState.Idle
    }


}
