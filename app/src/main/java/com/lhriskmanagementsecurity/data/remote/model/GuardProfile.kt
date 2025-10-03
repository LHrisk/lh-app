package com.lhriskmanagementsecurity.data.remote.model


import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class GuardProfile(
    val id: String,
    val email: String,
    val name: String,
    val role: String,
    val isActive: Boolean,
    val createdAt: String,
    val lastLoginAt: String?,
    val todayScans: Int,
    val totalScans: Int
) : Parcelable
