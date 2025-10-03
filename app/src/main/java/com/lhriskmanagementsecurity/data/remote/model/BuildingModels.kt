package com.lhriskmanagementsecurity.data.remote.model

import com.google.gson.annotations.SerializedName

data class AddBuildingRequest(
    @SerializedName("site") val buildingName: String
)

data class AddBuildingResponse(
    @SerializedName("message") val message: String,
    @SerializedName("siteId") val buildingId: String
)
