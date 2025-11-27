package com.lhriskmanagementsecurity.data.remote.model

data class SupervisorHistoryResponse(
    val supervisor: SupervisorHistorySupervisor,
    val historyCount: Int,
    val hoursBack: Int,
    val locationHistory: List<SupervisorLocationHistory>
)

data class SupervisorHistorySupervisor(
    val id: String,
    val name: String,
    val email: String,
    val areaCity: String?,
    val phone: String?
)

data class SupervisorLocationHistory(
    val timestamp: String,
    val latitude: Double,
    val longitude: Double,
    val siteName: String?,
    val isInsideSite: Boolean
)
