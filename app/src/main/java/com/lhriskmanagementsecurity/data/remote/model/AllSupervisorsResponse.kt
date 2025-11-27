package com.lhriskmanagementsecurity.data.remote.model

data class AllSupervisorsResponse(
    val total_supervisors: Int,
    val supervisors: List<SupervisorLocationInfo>
)

data class SupervisorLocationInfo(
    val supervisor_id: String,
    val supervisor_name: String,
    val area_city: String?,
    val last_update: String?,
    val coordinates: Coordinates?,
    val active_sites: List<String>?,
    val is_at_site: Boolean
)

data class Coordinates(val lat: Double, val lng: Double)
