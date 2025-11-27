package com.lhriskmanagementsecurity.ViewModal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lhriskmanagementsecurity.data.remote.model.AllSupervisorsTrackingResponse
import com.lhriskmanagementsecurity.data.remote.model.CurrentStatusResponse
import com.lhriskmanagementsecurity.data.remote.model.SupervisorHistoryResponse
import com.lhriskmanagementsecurity.data.repo.TrackingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class TrackingViewModel(private val repo: TrackingRepository) : ViewModel() {

    sealed class RegisterState {
        data object Idle : RegisterState()
        data object Loading : RegisterState()
        data class Success(val message: String) : RegisterState()
        data class Error(val message: String) : RegisterState()
    }

    private val _registerState = MutableStateFlow<RegisterState>(RegisterState.Idle)
    val registerState: StateFlow<RegisterState> = _registerState

    fun registerFcmToken(token: String) {
        viewModelScope.launch {
            _registerState.value = RegisterState.Loading
            try {
                val response = repo.registerFcmToken(token)
                if (response.isSuccessful) {
                    _registerState.value = RegisterState.Success("FCM Token Saved")
                } else {
                    _registerState.value =
                        RegisterState.Error("Failed: ${response.code()} - ${response.message()}")
                }
            } catch (e: Exception) {
                _registerState.value = RegisterState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun resetState() {
        _registerState.value = RegisterState.Idle
    }

    sealed class LocationState {
        object Idle : LocationState()
        object Loading : LocationState()
        data class Success(val message: String) : LocationState()
        data class Error(val message: String) : LocationState()
    }

    private val _locationState = MutableStateFlow<LocationState>(LocationState.Idle)
    val locationState: StateFlow<LocationState> = _locationState

    fun updateLocation(lat: Double, lng: Double) {
        viewModelScope.launch {
            _locationState.value = LocationState.Loading
            try {
                val response = repo.updateLocation(lat, lng)
                if (response.isSuccessful) {
                    _locationState.value = LocationState.Success("Location Updated")
                } else {
                    _locationState.value =
                        LocationState.Error("Failed: ${response.code()} - ${response.message()}")
                }
            } catch (e: Exception) {
                _locationState.value = LocationState.Error(e.message ?: "Unknown error")
            }
        }
    }

    sealed class CurrentStatusState {
        object Idle : CurrentStatusState()
        object Loading : CurrentStatusState()
        data class Success(val data: CurrentStatusResponse) : CurrentStatusState()
        data class Error(val message: String) : CurrentStatusState()
    }


    private val _currentStatusState = MutableStateFlow<CurrentStatusState>(CurrentStatusState.Idle)
    val currentStatusState: StateFlow<CurrentStatusState> = _currentStatusState

    fun getCurrentStatus() {
        viewModelScope.launch {
            _currentStatusState.value = CurrentStatusState.Loading
            try {
                val res = repo.getCurrentStatus()
                if (res.isSuccessful && res.body() != null) {
                    _currentStatusState.value = CurrentStatusState.Success(res.body()!!)
                } else {
                    _currentStatusState.value = CurrentStatusState.Error("Failed: ${res.code()}")
                }
            } catch (e: Exception) {
                _currentStatusState.value = CurrentStatusState.Error(e.message ?: "Unknown error")
            }
        }
    }

    sealed class AllSupervisorsTrackingState {
        object Idle : AllSupervisorsTrackingState()
        object Loading : AllSupervisorsTrackingState()
        data class Success(val data: AllSupervisorsTrackingResponse) : AllSupervisorsTrackingState()
        data class Error(val message: String) : AllSupervisorsTrackingState()
    }

    private val _allSupervisorsTrackingState = MutableStateFlow<AllSupervisorsTrackingState>(AllSupervisorsTrackingState.Idle)
    val allSupervisorsTrackingState: StateFlow<AllSupervisorsTrackingState> = _allSupervisorsTrackingState

    fun getAllSupervisorsTracking() {
        viewModelScope.launch {
            _allSupervisorsTrackingState.value = AllSupervisorsTrackingState.Loading
            try {
                val res = repo.getAllSupervisorsTracking()
                if (res.isSuccessful && res.body() != null) {
                    _allSupervisorsTrackingState.value = AllSupervisorsTrackingState.Success(res.body()!!)
                } else {
                    _allSupervisorsTrackingState.value =
                        AllSupervisorsTrackingState.Error("Failed: ${res.code()}")
                }
            } catch (e: Exception) {
                _allSupervisorsTrackingState.value =
                    AllSupervisorsTrackingState.Error(e.message ?: "Unknown error")
            }
        }
    }

    sealed class SupervisorHistoryState {
        object Idle : SupervisorHistoryState()
        object Loading : SupervisorHistoryState()
        data class Success(val data: SupervisorHistoryResponse) : SupervisorHistoryState()
        data class Error(val message: String) : SupervisorHistoryState()
    }

    private val _supervisorHistoryState = MutableStateFlow<SupervisorHistoryState>(SupervisorHistoryState.Idle)
    val supervisorHistoryState: StateFlow<SupervisorHistoryState> = _supervisorHistoryState


    fun fetchSupervisorHistory(id: String, hoursBack: Int) {
        viewModelScope.launch {
            _supervisorHistoryState.value = SupervisorHistoryState.Loading

            try {
                val res = repo.getSupervisorHistory(id, hoursBack)
                if (res.isSuccessful && res.body() != null) {
                    _supervisorHistoryState.value =
                        SupervisorHistoryState.Success(res.body()!!)
                } else {
                    _supervisorHistoryState.value =
                        SupervisorHistoryState.Error("Error: ${res.code()} - ${res.message()}")
                }
            } catch (e: Exception) {
                _supervisorHistoryState.value =
                    SupervisorHistoryState.Error(e.message ?: "Unknown error")
            }
        }
    }



}
