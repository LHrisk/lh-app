package com.lhriskmanagementsecurity.data.remote.model

import com.google.gson.annotations.SerializedName

data class SupervisorDashboardResponse(
    @SerializedName("statistics") val statistics: SupervisorStatsDto,
    @SerializedName("recent_scans") val recentScans: List<RecentScanDto>,
    @SerializedName("guard_activity") val guardActivity: List<Any>?, // not used now
    @SerializedName("area_info") val areaInfo: AreaInfoDto?
)

data class SupervisorStatsDto(
    @SerializedName("assigned_guards") val assignedGuards: Int,
    @SerializedName("qr_locations") val qrLocations: Int,
    @SerializedName("today_scans") val todayScans: Int,
    @SerializedName("this_week_scans") val thisWeekScans: Int
)

data class RecentScanDto(
    @SerializedName("id") val id: String,
    @SerializedName("guard_email") val guardEmail: String?,
    @SerializedName("guard_id") val guardId: String?,
    @SerializedName("qr_id") val qrId: String?,
    @SerializedName("original_scan_content") val originalScanContent: String?,
    @SerializedName("location_name") val locationName: String?,
    @SerializedName("scanned_at") val scannedAt: String?,
    @SerializedName("timestamp") val timestamp: String?,
    @SerializedName("device_lat") val deviceLat: Double?,
    @SerializedName("device_lng") val deviceLng: Double?,
    @SerializedName("address") val address: String?,
    @SerializedName("formatted_address") val formattedAddress: String?,
    @SerializedName("address_lookup_success") val addressLookupSuccess: Boolean?
)

data class AreaInfoDto(
    @SerializedName("state") val state: String?,
    @SerializedName("assigned_area") val assignedArea: String?,
    @SerializedName("state_full") val stateFull: String?,
    @SerializedName("country") val country: String?
)
