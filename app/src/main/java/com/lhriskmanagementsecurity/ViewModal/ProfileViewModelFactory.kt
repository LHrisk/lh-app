package com.lhriskmanagementsecurity.ViewModal


import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.lhriskmanagementsecurity.data.repo.ProfileRepository

class ProfileViewModelFactory(
    private val repo: ProfileRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProfileViewModel::class.java)) {
            return ProfileViewModel(repo) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
