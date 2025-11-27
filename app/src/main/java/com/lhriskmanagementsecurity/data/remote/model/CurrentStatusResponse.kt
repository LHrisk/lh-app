package com.lhriskmanagementsecurity.data.remote.model

data class CurrentStatusResponse(
    val supervisor_id: String,
    val supervisor_name: String,
    val current_status: CurrentStatus
)

data class CurrentStatus(
    val timestamp: String,
    val coordinates: Coordinates,
    val active_sites: List<String>,
    val entries: List<EntryEvent>,
    val exits: List<ExitEvent>
)

data class Coordinates(
    val lat: Double,
    val lng: Double
)

data class EntryEvent(
    val site_name: String,
    val location_type: String,
    val distance: Double
)

data class ExitEvent(
    val site_name: String,
    val location_type: String,
    val distance: Double
)
