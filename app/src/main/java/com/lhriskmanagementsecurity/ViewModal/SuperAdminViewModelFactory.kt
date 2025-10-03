package com.lhriskmanagementsecurity.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.lhriskmanagementsecurity.data.repo.SuperAdminRepository

class SuperAdminViewModelFactory(
    private val repo: SuperAdminRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SuperAdminViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SuperAdminViewModel(repo) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
