package com.lhriskmanagementsecurity.data.remote.model

import com.google.gson.annotations.SerializedName

data class TokenResponse(
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("token_type") val tokenType: String? = null,
    @SerializedName("expires_in") val expiresIn: Long? = null,
    // Some FastAPI templates return "user" object or "message" etc.
    @SerializedName("user") val user: GuardDto? = null,
    @SerializedName("message") val message: String? = null
)
