package com.lhriskmanagementsecurity.data.remote.model

import com.google.gson.annotations.SerializedName

data class GetSupervisorsResponse(
    @SerializedName("supervisors") val supervisors: List<SupervisorDto2>,
    @SerializedName("filters") val filters: SupervisorFiltersDto?
)

data class SupervisorFiltersDto(
    @SerializedName("area_city") val area_city: String?
)

data class SupervisorDto2(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String,
    @SerializedName("phone") val phone: String?,
    @SerializedName("areaCity") val areaCity: String,
    @SerializedName("isActive") val isActive: Boolean,
    @SerializedName("createdAt") val createdAt: String,
    @SerializedName("updatedAt") val updatedAt: String,
    @SerializedName("lastLogin") val lastLogin: String?, // It can be null
    @SerializedName("code") val code: String?,
    @SerializedName("userId") val userId: String?
)