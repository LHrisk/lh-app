package com.lhriskmanagementsecurity.ViewModal

import android.util.Log
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lhriskmanagementsecurity.data.remote.model.AdminDashboardResponse
import com.lhriskmanagementsecurity.data.repo.AdminRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import android.net.Uri
import com.lhriskmanagementsecurity.data.remote.model.GetSupervisorsResponse
import com.lhriskmanagementsecurity.data.remote.model.QrCodesResponse
import okhttp3.ResponseBody

class AdminViewModel(
    private val repo: AdminRepository
) : ViewModel() {

    // -------- Dashboard state --------
    sealed class DashboardState {
        object Idle : DashboardState()
        object Loading : DashboardState()
        data class Success(val data: AdminDashboardResponse) : DashboardState()
        data class Error(val message: String) : DashboardState()
    }
    private val _dashboardState = MutableStateFlow<DashboardState>(DashboardState.Idle)
    val dashboardState: StateFlow<DashboardState> = _dashboardState

    fun loadDashboard() {
        _dashboardState.value = DashboardState.Loading
        viewModelScope.launch {
            when (val res = repo.getAdminDashboard()) {
                is AdminRepository.DashboardResult.Success ->
                    _dashboardState.value = DashboardState.Success(res.data)
                is AdminRepository.DashboardResult.Error ->
                    _dashboardState.value = DashboardState.Error(
                        res.message.ifBlank { "Failed to load dashboard" }
                    )
            }
        }
    }

    sealed class DownloadState {
        object Idle : DownloadState()
        object Loading : DownloadState()
        data class Success(val uri: Uri, val fileName: String) : DownloadState()
        data class Error(val message: String) : DownloadState()
    }
    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState

    fun fetchAreaWiseReportAndSave(
        daysBack: Int,
        area: String?,
        site: String?, // Updated from buildingName
        saveToDisk: suspend (body: ResponseBody, suggestedName: String) -> Pair<Uri?, String?>
    ) {
        if (daysBack !in 1..30) {
            _downloadState.value = DownloadState.Error("days_back must be between 1 and 30")
            return
        }
        _downloadState.value = DownloadState.Loading
        viewModelScope.launch {
            when (val res = repo.downloadAreaWiseReport(daysBack, area, site)) { // Updated call
                is AdminRepository.DownloadResult.Error ->
                    _downloadState.value = DownloadState.Error(res.message.ifBlank { "Download failed" })
                is AdminRepository.DownloadResult.Success -> {
                    val suggested = buildString {
                        append("area_wise_report_").append(daysBack)
                        if (!area.isNullOrBlank()) append("_").append(area.replace("\\s+".toRegex(), "_"))
                        if (!site.isNullOrBlank()) append("_").append(site.replace("\\s+".toRegex(), "_")) // Updated from buildingName
                        append(".xlsx")
                    }
                    val (uri, finalName) = saveToDisk(res.body, suggested)
                    if (uri != null) _downloadState.value = DownloadState.Success(uri, finalName ?: suggested)
                    else _downloadState.value = DownloadState.Error("Failed to save the file")
                }
            }
        }
    }

    fun resetDownloadState() { _downloadState.value = DownloadState.Idle }
    fun resetDashboardState() { _dashboardState.value = DashboardState.Idle }

    // -------- Add Supervisor (NEW) --------
    sealed class AddSupervisorState {
        object Idle : AddSupervisorState()
        object Loading : AddSupervisorState()
        data class Success(val message: String) : AddSupervisorState()
        data class Error(val message: String) : AddSupervisorState()
    }
    private val _addSupervisorState = MutableStateFlow<AddSupervisorState>(AddSupervisorState.Idle)
    val addSupervisorState: StateFlow<AddSupervisorState> = _addSupervisorState

    fun addSupervisor(name: String, email: String? = null, password: String, areaCity: String, phone: String? = null) {
        // basic validation
        if (name.isBlank()) {
            _addSupervisorState.value = AddSupervisorState.Error("Name is required")
            return
        }
        if (password.length < 6) {
            _addSupervisorState.value = AddSupervisorState.Error("Password must be at least 6 characters")
            return
        }
        if (areaCity.isBlank()) {
            _addSupervisorState.value = AddSupervisorState.Error("Area/City is required")
            return
        }
        // Optional: Add phone validation if needed, e.g., if (phone != null && !phone.matches(...))

        _addSupervisorState.value = AddSupervisorState.Loading
        viewModelScope.launch {
            Log.d("AdminViewModel", "Adding supervisor: name=$name, email=$email, areaCity=$areaCity, phone=$phone")
            when (val res = repo.addSupervisor(name, email, password, areaCity, phone)) {
                is AdminRepository.AddSupervisorResult.Success -> {
                    val msg = res.data.message.ifBlank { "Supervisor added successfully" }
                    Log.d("AdminViewModel", "Supervisor added successfully: $msg")
                    _addSupervisorState.value = AddSupervisorState.Success(msg)
                }
                is AdminRepository.AddSupervisorResult.Error -> {
                    val errorMsg = res.message.ifBlank { "Failed to add supervisor" }
                    Log.e("AdminViewModel", "Failed to add supervisor: $errorMsg")
                    _addSupervisorState.value = AddSupervisorState.Error(errorMsg)
                }
            }
        }
    }

    fun resetAddSupervisorState() { _addSupervisorState.value = AddSupervisorState.Idle }

    // ViewModal/AdminViewModel.kt
    sealed class DeleteSupervisorState {
        object Idle : DeleteSupervisorState()
        object Loading : DeleteSupervisorState()
        data class Success(
            val message: String,
            val supervisorId: String,
            val deletedBy: String,
            val contactUsed: String
        ) : DeleteSupervisorState()
        data class Error(val message: String) : DeleteSupervisorState()
    }

    private val _deleteSupervisorState =
        kotlinx.coroutines.flow.MutableStateFlow<DeleteSupervisorState>(DeleteSupervisorState.Idle)
    val deleteSupervisorState: kotlinx.coroutines.flow.StateFlow<DeleteSupervisorState> = _deleteSupervisorState

    fun deleteSupervisor(name: String, area: String, email: String? = null, phone: String? = null) {
        if (name.isBlank()) { _deleteSupervisorState.value = DeleteSupervisorState.Error("Name is required"); return }
        if (area.isBlank()) { _deleteSupervisorState.value = DeleteSupervisorState.Error("Area is required"); return }
        if (email.isNullOrBlank() && phone.isNullOrBlank()) {
            _deleteSupervisorState.value = DeleteSupervisorState.Error("Email or Phone is required"); return
        }

        _deleteSupervisorState.value = DeleteSupervisorState.Loading
        viewModelScope.launch {
            when (val res = repo.deleteSupervisor(name, email, area, phone)) {
                is AdminRepository.DeleteSupervisorResult.Success -> {
                    val d = res.data
                    _deleteSupervisorState.value = DeleteSupervisorState.Success(
                        message = d.message,
                        supervisorId = d.supervisor_id,
                        deletedBy = d.deleted_by,
                        contactUsed = d.contact_used
                    )
                }
                is AdminRepository.DeleteSupervisorResult.Error ->
                    _deleteSupervisorState.value = DeleteSupervisorState.Error(res.message.ifBlank { "Failed to delete supervisor" })
            }
        }
    }

    fun resetDeleteSupervisorState() { _deleteSupervisorState.value = DeleteSupervisorState.Idle }

    // NEW: Get Supervisors State
    sealed class GetSupervisorsState {
        object Idle : GetSupervisorsState()
        object Loading : GetSupervisorsState()
        data class Success(val supervisors: GetSupervisorsResponse) : GetSupervisorsState()
        data class Error(val message: String) : GetSupervisorsState()
    }

    private val _getSupervisorsState = MutableStateFlow<GetSupervisorsState>(GetSupervisorsState.Idle)
    val getSupervisorsState: StateFlow<GetSupervisorsState> = _getSupervisorsState

    fun fetchSupervisors(areaCity: String? = null) {
        _getSupervisorsState.value = GetSupervisorsState.Loading
        viewModelScope.launch {
            when (val res = repo.getSupervisors(areaCity)) {
                is AdminRepository.GetSupervisorsResult.Success -> {
                    _getSupervisorsState.value = GetSupervisorsState.Success(res.data)
                }
                is AdminRepository.GetSupervisorsResult.Error -> {
                    val errorMsg = res.message.ifBlank { "Failed to get supervisors" }
                    _getSupervisorsState.value = GetSupervisorsState.Error(errorMsg)
                }
            }
        }
    }


    sealed class ChangeSupervisorPasswordState {
        object Idle : ChangeSupervisorPasswordState()
        object Loading : ChangeSupervisorPasswordState()
        data class Success(val message: String) : ChangeSupervisorPasswordState()
        data class Error(val message: String) : ChangeSupervisorPasswordState()
    }

    private val _changeSupervisorPasswordState =
        MutableStateFlow<ChangeSupervisorPasswordState>(ChangeSupervisorPasswordState.Idle)
    val changeSupervisorPasswordState: StateFlow<ChangeSupervisorPasswordState> = _changeSupervisorPasswordState

    fun changeSupervisorPassword(email: String?, phone: String?, newPassword: String) {
        if (newPassword.length < 6) {
            _changeSupervisorPasswordState.value =
                ChangeSupervisorPasswordState.Error("Password must be at least 6 characters")
            return
        }
        if (email.isNullOrBlank() && phone.isNullOrBlank()) {
            _changeSupervisorPasswordState.value =
                ChangeSupervisorPasswordState.Error("Email or Phone is required")
            return
        }

        _changeSupervisorPasswordState.value = ChangeSupervisorPasswordState.Loading
        viewModelScope.launch {
            when (val res = repo.changeSupervisorPassword(email, phone, newPassword)) {
                is AdminRepository.ChangeSupervisorPasswordResult.Success -> {
                    _changeSupervisorPasswordState.value = ChangeSupervisorPasswordState.Success(res.data.message)
                }
                is AdminRepository.ChangeSupervisorPasswordResult.Error -> {
                    _changeSupervisorPasswordState.value = ChangeSupervisorPasswordState.Error(res.message)
                }
            }
        }
    }

    fun resetChangeSupervisorPasswordState() {
        _changeSupervisorPasswordState.value = ChangeSupervisorPasswordState.Idle
    }

    // -------- QR Codes (Admin) --------
    sealed class QrCodesState {
        object Idle : QrCodesState()
        object Loading : QrCodesState()
        data class Success(val data: QrCodesResponse) : QrCodesState()
        data class Error(val message: String) : QrCodesState()
    }

    private val _qrCodesState = MutableStateFlow<QrCodesState>(QrCodesState.Idle)
    val qrCodesState: StateFlow<QrCodesState> = _qrCodesState

    fun loadQrCodes(site: String? = null) {
        _qrCodesState.value = QrCodesState.Loading
        viewModelScope.launch {
            when (val res = repo.getQrCodes(site)) {
                is AdminRepository.GetQrCodesResult.Success -> {
                    _qrCodesState.value = QrCodesState.Success(res.data)
                }
                is AdminRepository.GetQrCodesResult.Error -> {
                    _qrCodesState.value = QrCodesState.Error(res.message.ifBlank { "Failed to load QR codes" })
                }
            }
        }
    }

    fun resetQrCodesState() {
        _qrCodesState.value = QrCodesState.Idle
    }


    sealed class CreateQrState {
        object Idle : CreateQrState()
        object Loading : CreateQrState()
        data class Success(val uri: Uri, val fileName: String) : CreateQrState()
        data class Error(val message: String) : CreateQrState()
    }

    private val _createQrState = MutableStateFlow<CreateQrState>(CreateQrState.Idle)
    val createQrState: StateFlow<CreateQrState> = _createQrState

    fun createAdminQrAndSave(
        site: String,
        postName: String,
        saveToDisk: suspend (body: ResponseBody, suggestedName: String) -> Pair<Uri?, String?>
    ) {
        if (site.isBlank() || postName.isBlank()) {
            _createQrState.value = CreateQrState.Error("Both Site and Post name are required")
            return
        }

        _createQrState.value = CreateQrState.Loading
        viewModelScope.launch {
            when (val res = repo.createAdminQr(site, postName)) {
                is AdminRepository.CreateQrResult.Success -> {
                    val suggestedName = "${site}_${postName}_qr.png"
                    val (uri, finalName) = saveToDisk(res.body, suggestedName)
                    if (uri != null)
                        _createQrState.value = CreateQrState.Success(uri, finalName ?: suggestedName)
                    else
                        _createQrState.value = CreateQrState.Error("Failed to save QR file")
                }
                is AdminRepository.CreateQrResult.Error -> {
                    _createQrState.value = CreateQrState.Error(res.message)
                }
            }
        }
    }

    fun resetCreateQrState() {
        _createQrState.value = CreateQrState.Idle
    }

}
