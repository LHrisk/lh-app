package com.lhriskmanagementsecurity.data.remote.model

import com.google.gson.annotations.SerializedName

data class QrCode(
    @SerializedName("qr_id")
    val qrId: String,

    @SerializedName("site")
    val site: String,

    @SerializedName("post")
    val post: String,

    @SerializedName("qr_content")
    val qrContent: String,

    @SerializedName("qr_image")
    val qrImage: String? = null,   // ✅ made nullable in case backend doesn’t send it

    @SerializedName("created_at")
    val createdAt: String,

    @SerializedName("updated_at")
    val updatedAt: String
)

data class QrCodesResponse(
    @SerializedName("qr_codes")
    val qrCodes: List<QrCode>,

    @SerializedName("total")
    val total: Int,

    @SerializedName("site_filter")
    val siteFilter: String? = null,

    @SerializedName("message")
    val message: String
)
