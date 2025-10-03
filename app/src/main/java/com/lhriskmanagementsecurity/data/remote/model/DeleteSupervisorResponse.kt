package com.lhriskmanagementsecurity.data.remote.model

import com.google.gson.annotations.SerializedName

data class DeleteSupervisorResponse(
    @SerializedName("message") val message: String,
    @SerializedName("supervisor_id") val supervisor_id: String,
    @SerializedName("name") val name: String,
    @SerializedName("area") val area: String,
    @SerializedName("deleted_by") val deleted_by: String,
    @SerializedName("contact_used") val contact_used: String
)