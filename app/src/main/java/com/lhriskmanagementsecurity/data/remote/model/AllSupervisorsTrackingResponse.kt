package com.lhriskmanagementsecurity.data.remote.model

data class AllSupervisorsTrackingResponse(
    val total_supervisors: Int,
    val supervisors: List<SupervisorTrackingItem>,
    val timestamp: String
)

data class SupervisorTrackingItem(
    val supervisor_id: String,
    val supervisor_name: String,
    val email: String,
    val area_city: String?,
    val last_update: String?,
    val coordinates: Coordinates?,
    val active_sites: List<String>,
    val is_at_site: Boolean
)
