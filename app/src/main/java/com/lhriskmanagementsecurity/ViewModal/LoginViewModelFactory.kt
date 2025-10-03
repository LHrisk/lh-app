package com.lhriskmanagementsecurity.ViewModal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.lhriskmanagementsecurity.data.repo.AuthRepository

class LoginViewModelFactory(
    private val repo: AuthRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LoginViewModal::class.java)) {
            return LoginViewModal(repo) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
