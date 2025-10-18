package com.lhriskmanagementsecurity.data.remote.model

import com.google.gson.annotations.SerializedName

data class AdminDashboardResponse(
    @SerializedName("stats") val stats: AdminStatsDto,
    @SerializedName("recentActivity") val recentActivity: List<RecentActivity>,
    @SerializedName("adminInfo") val adminInfo: AdminInfoDto,
    @SerializedName("supervisors") val supervisors: List<SupervisorDto_2>,
    @SerializedName("guards") val guards: List<GuardDto2>
)

data class AdminStatsDto(
    @SerializedName("totalSupervisors") val totalSupervisors: Int,
    @SerializedName("totalGuards") val totalGuards: Int,
    @SerializedName("scansToday") val scansToday: Int,
    @SerializedName("supervisorScansToday") val supervisorScansToday: Int,
    @SerializedName("guardScansToday") val guardScansToday: Int
)

//data class RecentActivityDto(
//    @SerializedName("_id") val id: String,
//    @SerializedName("scannerId") val scannerId: String?,
//    @SerializedName("scannerEmail") val scannerEmail: String?,
//    @SerializedName("scannerName") val scannerName: String?,
//    @SerializedName("scannerType") val scannerType: String?,
//    @SerializedName("site") val site: String?,
//    @SerializedName("post") val post: String?,
//    @SerializedName("qrType") val qrType: String?,
//    @SerializedName("scannedAt") val scannedAt: String?,
//    @SerializedName("deviceLat") val deviceLat: Double?,
//    @SerializedName("deviceLng") val deviceLng: Double?,
//    @SerializedName("address") val address: String?
//)

data class AdminInfoDto(
    @SerializedName("_id") val id: String,
    @SerializedName("email") val email: String,
    @SerializedName("name") val name: String,
    @SerializedName("role") val role: String
)

data class SupervisorDto_2(
    @SerializedName("name") val name: String,
    @SerializedName("contact") val contact: String
)

data class GuardDto2(
    @SerializedName("name") val name: String,
    @SerializedName("contact") val contact: String
)
