package com.lhriskmanagementsecurity.ViewModal


import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lhriskmanagementsecurity.data.remote.model.GuardProfile
import com.lhriskmanagementsecurity.data.repo.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val repo: ProfileRepository
) : ViewModel() {

    sealed class UiState {
        object Idle : UiState()
        object Loading : UiState()
        data class Success(val profile: GuardProfile) : UiState()
        data class Error(val message: String) : UiState()
    }

    private val _state = MutableStateFlow<UiState>(UiState.Idle)
    val state: StateFlow<UiState> = _state

    fun loadProfile() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            when (val res = repo.loadProfile()) {
                is ProfileRepository.Result.Success -> _state.value = UiState.Success(res.data)
                is ProfileRepository.Result.Error   -> _state.value = UiState.Error(res.message)
            }
        }
    }
}
