package com.lhriskmanagementsecurity.ViewModal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.lhriskmanagementsecurity.data.repo.SupervisorRepository

class SupervisorViewModelFactory(
    private val repo: SupervisorRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SupervisorViewModel::class.java)) {
            return SupervisorViewModel(repo) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}