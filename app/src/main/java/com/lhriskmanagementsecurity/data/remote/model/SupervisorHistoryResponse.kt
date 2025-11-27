package com.lhriskmanagementsecurity.data.remote.model

data class SupervisorHistoryResponse(
    val history_count: Int,
    val location_history: List<LocationRecord>
)

data class LocationRecord(
    val timestamp: String?,
    val coordinates: Coordinates?,
    val active_sites: List<String>?,
    val entries: List<StatusEvent>?,
    val exits: List<StatusEvent>?
)
