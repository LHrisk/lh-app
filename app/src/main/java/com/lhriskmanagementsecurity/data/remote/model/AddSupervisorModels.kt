package com.lhriskmanagementsecurity.data.remote.model

import com.google.gson.annotations.SerializedName

data class AddSupervisorRequest(
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String?=null,
    @SerializedName("password") val password: String,
    @SerializedName("areaCity") val areaCity: String,
    @SerializedName("phone") val phone: String? = null // New phone field
)

data class AddSupervisorResponse(
    @SerializedName("message") val message: String,
    @SerializedName("supervisor") val supervisor: SupervisorDto
)

data class SupervisorDto(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String,
    @SerializedName("phone") val phone: String?,
    @SerializedName("areaCity") val areaCity: String,
    @SerializedName("adminName") val adminName: String?
)
