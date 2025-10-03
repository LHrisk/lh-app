package com.lhriskmanagementsecurity.data.remote.model

import com.google.gson.annotations.SerializedName

data class ProfileResponse(
    @SerializedName("guard") val guard: GuardDto,
    @SerializedName("statistics") val statistics: StatisticsDto
)

data class GuardDto(
    @SerializedName("_id") val id: String,
    @SerializedName("email") val email: String,
    @SerializedName("name") val name: String,
    @SerializedName("role") val role: String,
    @SerializedName("isActive") val isActive: Boolean,
    @SerializedName("createdAt") val createdAt: String,
    @SerializedName("lastLoginAt") val lastLoginAt: String?
)

data class StatisticsDto(
    @SerializedName("today_scans") val todayScans: Int,
    @SerializedName("total_scans") val totalScans: Int
)
