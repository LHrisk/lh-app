package com.lhriskmanagementsecurity.data.remote.model

import com.google.gson.annotations.SerializedName

data class AdminDashboardResponse(
    @SerializedName("stats") val stats: AdminStatsDto,
    @SerializedName("recentActivity") val recentActivity: List<RecentActivityDto>,
    @SerializedName("adminInfo") val adminInfo: AdminInfoDto
)

data class AdminStatsDto(
    @SerializedName("totalUsers") val totalUsers: Int,
    @SerializedName("totalSupervisors") val totalSupervisors: Int,
    @SerializedName("totalGuards") val totalGuards: Int,
    @SerializedName("scansToday") val scansToday: Int
)

data class RecentActivityDto(
    @SerializedName("_id") val id: String,
    @SerializedName("guardId") val guardId: String?,
    @SerializedName("guardEmail") val guardEmail: String?,
    @SerializedName("guardName") val guardName: String?, // New field
    @SerializedName("organization") val organization: String?, // New field
    @SerializedName("site") val site: String?, // New field
    @SerializedName("qrId") val qrId: String?,
    @SerializedName("scannedAt") val scannedAt: String?,
    @SerializedName("deviceLat") val deviceLat: Double?,
    @SerializedName("deviceLng") val deviceLng: Double?,
    @SerializedName("address") val address: String?,
    @SerializedName("timestampIST") val timestampIST: String?,
    @SerializedName("supervisorId") val supervisorId: String?
)

data class AdminInfoDto(
    @SerializedName("_id") val id: String,
    @SerializedName("email") val email: String,
    @SerializedName("name") val name: String,
    @SerializedName("role") val role: String
)
