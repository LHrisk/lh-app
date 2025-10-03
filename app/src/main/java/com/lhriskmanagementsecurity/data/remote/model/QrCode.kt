package com.lhriskmanagementsecurity.data.remote.model

import com.google.gson.annotations.SerializedName

data class QrCode(
    @SerializedName("qr_id")
    val qrId: String,
    val site: String,
    val post: String,
    @SerializedName("created_at")
    val createdAt: String,
    @SerializedName("updated_at")
    val updatedAt: String
)

data class QrCodesResponse(
    @SerializedName("qr_codes")
    val qrCodes: List<QrCode>,
    val total: Int,
    @SerializedName("site_filter")
    val siteFilter: String?,
    val message: String
)