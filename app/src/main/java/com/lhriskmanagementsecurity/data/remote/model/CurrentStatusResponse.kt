package com.lhriskmanagementsecurity.data.remote.model

data class CurrentStatusResponse(
    val supervisor_id: String?,
    val supervisor_name: String?,
    val current_status: CurrentStatusData?,
    val location_history: List<LocationHistoryItem>?,
    val tracking_enabled: Boolean?
)

data class CurrentStatusData(
    val timestamp: String?,
    val coordinates: Coordinates?,
    val active_sites: List<String>?,
    val entries: List<StatusEvent>?,
    val exits: List<StatusEvent>?
)

data class StatusEvent(
    val site_name: String?,
    val location_type: String?,
    val distance: Double?,
    val entry_time: String?,
    val exit_time: String?
)

data class LocationHistoryItem(
    val timestamp: String?,
    val coordinates: Coordinates?,
    val active_sites: List<String>?,
    val entries: List<StatusEvent>?,
    val exits: List<StatusEvent>?
)
