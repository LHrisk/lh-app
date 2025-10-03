package com.lhriskmanagementsecurity.ViewModal

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewModelScope
import com.lhriskmanagementsecurity.data.remote.model.GuardsResponse
import com.lhriskmanagementsecurity.data.remote.model.QrCodesResponse
import com.lhriskmanagementsecurity.data.remote.model.SitesResponse
import com.lhriskmanagementsecurity.data.remote.model.SupervisorDashboardResponse
import com.lhriskmanagementsecurity.data.repo.SupervisorRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class SupervisorViewModel(
    private val repo: SupervisorRepository
) : ViewModel() {

    sealed class AddBuildingState {
        object Idle : AddBuildingState()
        object Loading : AddBuildingState()
        data class Success(
            val buildingId: String,
            val message: String
        ) : AddBuildingState()
        data class Error(val message: String) : AddBuildingState()
    }

    private val _addBuildingState = MutableStateFlow<AddBuildingState>(AddBuildingState.Idle)
    val addBuildingState: StateFlow<AddBuildingState> = _addBuildingState

    fun addBuilding(name: String) {
        if (name.isBlank()) {
            _addBuildingState.value = AddBuildingState.Error("Site name is required")
            return
        }
        _addBuildingState.value = AddBuildingState.Loading
        viewModelScope.launch {
            when (val res = repo.addBuilding(name)) {
                is SupervisorRepository.Result.Success -> {
                    val successMessage = res.data.message.ifBlank { "Site added successfully" }
                    _addBuildingState.value = AddBuildingState.Success(
                        buildingId = res.data.buildingId,
                        message = successMessage
                    )
                }
                is SupervisorRepository.Result.Error -> {
                    _addBuildingState.value = AddBuildingState.Error(
                        res.message.ifBlank { "Failed to add Site" }
                    )
                }
            }
        }
    }

    fun resetAddBuildingState() {
        _addBuildingState.value = AddBuildingState.Idle
    }

    sealed class DownloadState {
        object Idle : DownloadState()
        object Loading : DownloadState()
        data class Success(val uri: Uri, val fileName: String) : DownloadState()
        data class Error(val message: String) : DownloadState()
    }

    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState

    /**
     * The actual saving to disk will be triggered by the Fragment (needs Context).
     * This function fetches the ResponseBody and returns it to the Fragment via a callback.
     */
    fun fetchExcelAndThenSave(
        daysBack: Int,
        buildingName: String?,
        saveToDisk: suspend (body: okhttp3.ResponseBody, suggestedName: String) -> Pair<Uri?, String?>
    ) {
        if (daysBack !in 1..30) {
            _downloadState.value = DownloadState.Error("days_back must be between 1 and 30")
            return
        }

        _downloadState.value = DownloadState.Loading
        viewModelScope.launch {
            when (val res = repo.generateExcelReport(daysBack, buildingName)) {
                is SupervisorRepository.DownloadResult.Error -> {
                    _downloadState.value = DownloadState.Error(res.message.ifBlank { "Download failed" })
                }
                is SupervisorRepository.DownloadResult.Success -> {
                    val suggested = buildString {
                        append("guard_report_")
                        append(daysBack)
                        if (!buildingName.isNullOrBlank()) {
                            append("_")
                            append(buildingName.replace("\\s+".toRegex(), "_"))
                        }
                        append(".xlsx")
                    }
                    val (uri, finalName) = saveToDisk(res.body, suggested)
                    if (uri != null) {
                        _downloadState.value = DownloadState.Success(uri, finalName ?: suggested)
                    } else {
                        _downloadState.value = DownloadState.Error("Failed to save the file")
                    }
                }
            }
        }
    }

    fun resetDownloadState() { _downloadState.value = DownloadState.Idle }

    sealed class DashboardState {
        object Idle : DashboardState()
        object Loading : DashboardState()
        data class Success(val data: SupervisorDashboardResponse) : DashboardState()
        data class Error(val message: String) : DashboardState()
    }

    private val _dashboardState = MutableStateFlow<DashboardState>(DashboardState.Idle)
    val dashboardState: StateFlow<DashboardState> = _dashboardState

    fun loadDashboard() {
        _dashboardState.value = DashboardState.Loading
        viewModelScope.launch {
            when (val res = repo.getSupervisorDashboard()) {
                is SupervisorRepository.DashboardResult.Success ->
                    _dashboardState.value = DashboardState.Success(res.data)
                is SupervisorRepository.DashboardResult.Error ->
                    _dashboardState.value = DashboardState.Error(res.message.ifBlank { "Failed to load dashboard" })
            }
        }
    }

    fun resetDashboard() { _dashboardState.value = DashboardState.Idle }


    // --- ADD GUARD STATE ---
    sealed class AddGuardState {
        object Idle : AddGuardState()
        object Loading : AddGuardState()
        data class Success(
            val message: String,
            val guardName: String,
            val guardEmail: String,
            val credentialsSent: Boolean
        ) : AddGuardState()
        data class Error(val message: String) : AddGuardState()
    }

    private val _addGuardState = MutableStateFlow<AddGuardState>(AddGuardState.Idle)
    val addGuardState: StateFlow<AddGuardState> = _addGuardState

    fun addGuard(name: String, email: String, phone: String, password: String) {
        // quick validations
        if (name.isBlank()) { _addGuardState.value = AddGuardState.Error("Name is required"); return }

        if (password.length < 6) {
            _addGuardState.value = AddGuardState.Error("Password must be at least 6 characters")
            return
        }

        _addGuardState.value = AddGuardState.Loading
        viewModelScope.launch {
            when (val res = repo.addGuard(name, email, phone, password)) {
                is SupervisorRepository.AddGuardResult.Success -> {
                    val g = res.data.guard
                    _addGuardState.value = AddGuardState.Success(
                        message = res.data.message,
                        guardName = g.name,
                        guardEmail = g.email,
                        credentialsSent = res.data.credentialsSent
                    )
                }
                is SupervisorRepository.AddGuardResult.Error -> {
                    _addGuardState.value = AddGuardState.Error(res.message.ifBlank { "Failed to add guard" })
                }
            }
        }
    }

    fun resetAddGuardState() { _addGuardState.value = AddGuardState.Idle }


    // ViewModal/SupervisorViewModel.kt
    sealed class DeleteGuardState {
        object Idle : DeleteGuardState()
        object Loading : DeleteGuardState()
        data class Success(
            val message: String
        ) : DeleteGuardState()
        data class Error(val message: String) : DeleteGuardState()
    }

    private val _deleteGuardState = MutableStateFlow<DeleteGuardState>(DeleteGuardState.Idle)
    val deleteGuardState: StateFlow<DeleteGuardState> = _deleteGuardState

    fun deleteGuard(name: String, email: String, phone: String) {
        if (name.isBlank()) { _deleteGuardState.value = DeleteGuardState.Error("Name is required"); return }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _deleteGuardState.value = DeleteGuardState.Error("Enter a valid email")
            return
        }
        _deleteGuardState.value = DeleteGuardState.Loading
        viewModelScope.launch {
            when (val res = repo.deleteGuard(name, email, phone)) {
                is SupervisorRepository.DeleteGuardResult.Success -> {
                    val d = res.data
                    _deleteGuardState.value = DeleteGuardState.Success(
                        message = d.message
                    )
                }
                is SupervisorRepository.DeleteGuardResult.Error -> {
                    _deleteGuardState.value = DeleteGuardState.Error(res.message.ifBlank { "Failed to delete guard" })
                }
            }
        }
    }

    fun resetDeleteGuardState() { _deleteGuardState.value = DeleteGuardState.Idle }

    // ViewModal/SupervisorViewModel.kt
    sealed class CreateQrState {
        object Idle : CreateQrState()
        object Loading : CreateQrState()
        data class Success(val uri: android.net.Uri, val fileName: String) : CreateQrState()
        data class Error(val message: String) : CreateQrState()
    }

    private val _createQrState = MutableStateFlow<CreateQrState>(CreateQrState.Idle)
    val createQrState: StateFlow<CreateQrState> = _createQrState

    fun createQrAndThenSave(
        organization: String,
        site: String,
        saveToDisk: suspend (body: okhttp3.ResponseBody, suggestedName: String) -> Pair<android.net.Uri?, String?>
    ) {
        if (organization.isBlank()) { _createQrState.value = CreateQrState.Error("Organization name is required"); return }
        if (site.isBlank()) { _createQrState.value = CreateQrState.Error("Site name is required"); return }

        _createQrState.value = CreateQrState.Loading
        viewModelScope.launch {
            when (val res = repo.createQr(organization, site)) {
                is SupervisorRepository.CreateQrResult.Error ->
                    _createQrState.value = CreateQrState.Error(res.message.ifBlank { "Failed to generate QR" })
                is SupervisorRepository.CreateQrResult.Success -> {
                    val suggested = "qr_${organization.replace("\\s+".toRegex(), "_")}_${site.replace("\\s+".toRegex(), "_")}.png"
                    val (uri, finalName) = saveToDisk(res.body, suggested)
                    if (uri != null) {
                        _createQrState.value = CreateQrState.Success(uri, finalName ?: suggested)
                    } else {
                        _createQrState.value = CreateQrState.Error("Failed to save QR")
                    }
                }
            }
        }
    }

    fun resetCreateQrState() { _createQrState.value = CreateQrState.Idle }

    sealed class SitesState {
        object Idle : SitesState()
        object Loading : SitesState()
        data class Success(val data: SitesResponse) : SitesState()
        data class Error(val message: String) : SitesState()
    }

    private val _sitesState = MutableStateFlow<SitesState>(SitesState.Idle)
    val sitesState: StateFlow<SitesState> = _sitesState

    fun loadSites() {
        _sitesState.value = SitesState.Loading
        viewModelScope.launch {
            when (val res = repo.getSites()) {
                is SupervisorRepository.SitesResult.Success ->
                    _sitesState.value = SitesState.Success(res.data)
                is SupervisorRepository.SitesResult.Error ->
                    _sitesState.value = SitesState.Error(res.message.ifBlank { "Failed to load sites" })
            }
        }
    }

    fun resetSitesState() { _sitesState.value = SitesState.Idle }

    sealed class GuardsState {
        object Idle : GuardsState()
        object Loading : GuardsState()
        data class Success(val data: GuardsResponse) : GuardsState()
        data class Error(val message: String) : GuardsState()
    }

    private val _guardsState = MutableStateFlow<GuardsState>(GuardsState.Idle)
    val guardsState: StateFlow<GuardsState> = _guardsState

    fun loadGuards() {
        _guardsState.value = GuardsState.Loading
        viewModelScope.launch {
            when (val res = repo.getGuards()) {
                is SupervisorRepository.GuardsResult.Success ->
                    _guardsState.value = GuardsState.Success(res.data)
                is SupervisorRepository.GuardsResult.Error ->
                    _guardsState.value = GuardsState.Error(res.message.ifBlank { "Failed to load guards" })
            }
        }
    }

    fun resetGuardsState() { _guardsState.value = GuardsState.Idle }


    sealed class QrCodesState {
        object Idle : QrCodesState()
        object Loading : QrCodesState()
        data class Success(val data: QrCodesResponse) : QrCodesState()
        data class Error(val message: String) : QrCodesState()
    }

    private val _qrCodesState = MutableStateFlow<QrCodesState>(QrCodesState.Idle)
    val qrCodesState: StateFlow<QrCodesState> = _qrCodesState

    fun loadQrCodes(site: String) {
        _qrCodesState.value = QrCodesState.Loading
        viewModelScope.launch {
            when (val res = repo.getQrCodes(site)) {
                is SupervisorRepository.QrCodesResult.Success -> {
                    _qrCodesState.value = QrCodesState.Success(res.data)
                }
                is SupervisorRepository.QrCodesResult.Error -> {
                    _qrCodesState.value = QrCodesState.Error(res.message.ifBlank { "Failed to load QR codes" })
                }
            }
        }
    }

    fun resetQrCodesState() {
        _qrCodesState.value = QrCodesState.Idle
    }

    sealed class ChangeGuardPasswordState {
        object Idle : ChangeGuardPasswordState()
        object Loading : ChangeGuardPasswordState()
        data class Success(val message: String) : ChangeGuardPasswordState()
        data class Error(val message: String) : ChangeGuardPasswordState()
    }

    private val _changeGuardPasswordState =
        MutableStateFlow<ChangeGuardPasswordState>(ChangeGuardPasswordState.Idle)
    val changeGuardPasswordState: StateFlow<ChangeGuardPasswordState> = _changeGuardPasswordState

    fun changeGuardPassword(email: String?, phone: String?, newPassword: String) {
        if (newPassword.length < 6) {
            _changeGuardPasswordState.value =
                ChangeGuardPasswordState.Error("Password must be at least 6 characters")
            return
        }
        if (email.isNullOrBlank() && phone.isNullOrBlank()) {
            _changeGuardPasswordState.value =
                ChangeGuardPasswordState.Error("Email or Phone is required")
            return
        }

        _changeGuardPasswordState.value = ChangeGuardPasswordState.Loading
        viewModelScope.launch {
            when (val res = repo.changeGuardPassword(email, phone, newPassword)) {
                is SupervisorRepository.ChangeGuardPasswordResult.Success ->
                    _changeGuardPasswordState.value =
                        ChangeGuardPasswordState.Success(res.data.message)

                is SupervisorRepository.ChangeGuardPasswordResult.Error ->
                    _changeGuardPasswordState.value =
                        ChangeGuardPasswordState.Error(res.message)
            }
        }
    }

    fun resetChangeGuardPasswordState() {
        _changeGuardPasswordState.value = ChangeGuardPasswordState.Idle
    }

}

