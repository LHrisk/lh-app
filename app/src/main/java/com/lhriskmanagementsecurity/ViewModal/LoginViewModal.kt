package com.lhriskmanagementsecurity.ViewModal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lhriskmanagementsecurity.auth.TokenManager
import com.lhriskmanagementsecurity.data.remote.model.GuardLoginModal
import com.lhriskmanagementsecurity.data.remote.model.GuardLoginResponse
import com.lhriskmanagementsecurity.data.remote.model.TokenResponse
import com.lhriskmanagementsecurity.data.repo.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class LoginViewModal(
    private val repo: AuthRepository
) : ViewModel() {

    sealed class UiState {
        object Idle : UiState()
        object Loading : UiState()
        data class Success(val token: TokenResponse) : UiState()
        data class Error(val message: String) : UiState()
    }

    private val _state = MutableStateFlow<UiState>(UiState.Idle)
    val state: StateFlow<UiState> = _state

    fun login(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            _state.value = UiState.Error("Username and password are required")
            return
        }

        _state.value = UiState.Loading
        viewModelScope.launch {
            when (val res = repo.login(username, password)) {
                is AuthRepository.Result.Success -> _state.value = UiState.Success(res.data)
                is AuthRepository.Result.Error -> _state.value = UiState.Error(res.message.ifBlank { "Login failed" })
            }
        }
    }

    sealed class LoginUiState {
        object Idle : LoginUiState()
        object Loading : LoginUiState()
        data class Success(val token: GuardLoginResponse) : LoginUiState()
        data class Error(val message: String) : LoginUiState()
    }

    private val _login_state = MutableStateFlow<LoginUiState>(LoginUiState.Idle)
    val login_state: StateFlow<LoginUiState> = _login_state

    fun guard_login(name: String, phone: String, password: String) {
        if (name.isBlank() || phone.isBlank() || password.isBlank()) {
            _login_state.value = LoginUiState.Error("All fields are required")
            return
        }

        _login_state.value = LoginUiState.Loading

        viewModelScope.launch {
            when (val res = repo.guard_login(GuardLoginModal(name, phone, password))) {

                is AuthRepository.LoginResult.Success -> {
                    // Save token
                    TokenManager.saveTokens(res.data.access_token, null)

                    _login_state.value = LoginUiState.Success(res.data)
                }

                is AuthRepository.LoginResult.Error -> {
                    _login_state.value =
                        LoginUiState.Error(res.message.ifBlank { "Guard login failed" })
                }
            }
        }
    }



    /** Prefer server user.role (String). Else decode from JWT. */
    fun deriveRoles(token: TokenResponse): List<String> {
        token.user?.role?.let { roleStr ->
            if (roleStr.isNotBlank()) return listOf(roleStr)
        }
        val access = token.accessToken.orEmpty()
        return if (access.isNotBlank()) TokenManager.extractRolesFromAccessToken(access) else emptyList()
    }
}
