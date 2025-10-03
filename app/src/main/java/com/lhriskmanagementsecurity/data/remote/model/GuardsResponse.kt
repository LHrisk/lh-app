// In a new file: com.lhriskmanagementsecurity.data.remote.model.GuardsResponse.kt
package com.lhriskmanagementsecurity.data.remote.model

import com.google.gson.annotations.SerializedName

data class GuardsResponse(
    val guards: List<Guard>,
    @SerializedName("total_guards")
    val totalGuards: Int
)

data class Guard(
    @SerializedName("guard_id")
    val guardId: String,
    @SerializedName("guard_internal_id")
    val guardInternalId: String,
    val name: String,
    val email: String,
    val phone: String,
    @SerializedName("area_city")
    val areaCity: String,
    @SerializedName("is_active")
    val isActive: Boolean,
    @SerializedName("created_at")
    val createdAt: String,
    @SerializedName("created_by")
    val createdBy: String,
    @SerializedName("supervisor_id")
    val supervisorId: String
)