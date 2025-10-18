package com.lhriskmanagementsecurity.data.remote.model

data class SuperAdminDashboardResponse(
    val stats: Stats,
    val recentActivity: List<RecentActivity>,
    val superAdminInfo: SuperAdminInfo,
    val users: List<User>,
    val supervisors: List<Supervisor>,
    val guards: List<Guard_>
)

data class Stats(
    val totalUsers: Int,
    val totalSupervisors: Int,
    val totalGuards: Int,
    val scansToday: Int,
    val supervisorScansToday: Int,
    val guardScansToday: Int
)

data class RecentActivity(
    val _id: String,
    val scannerId: String,
    val scannerEmail: String?,
    val scannerName: String,
    val scannerType: String,
    val site: String,
    val post: String?,
    val qrType: String,
    val scannedAt: String,
    val deviceLat: Double,
    val deviceLng: Double,
    val address: String?
)

data class SuperAdminInfo(
    val _id: String,
    val email: String,
    val name: String,
    val role: String
)

data class User(
    val name: String,
    val contact: String,
    val role: String,
    val area: String
)

data class Supervisor(
    val name: String,
    val contact: String,
    val area: String
)

data class Guard_(
    val name: String,
    val contact: String,
    val area: String
)
