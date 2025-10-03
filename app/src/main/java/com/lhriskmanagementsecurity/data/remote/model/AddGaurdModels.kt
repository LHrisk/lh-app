package com.lhriskmanagementsecurity.data.remote.model

import com.google.gson.annotations.SerializedName


data class AddGuardRequest(
    val name: String,
    val email: String,
    val phone: String,
    val password: String
)


data class AddGuardResponse(
    val message: String,
    val guard: GuardDto,
    @SerializedName("credentials_sent") val credentialsSent: Boolean,
    val note: String?
)
