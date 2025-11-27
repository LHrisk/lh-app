package com.lhriskmanagementsecurity.data.remote.model

data class GuardLoginModal(
    val name: String,
    val phone: String,
    val password: String,
)

data class GuardLoginResponse(
    val access_token: String,
    val token_type: String,
    val user: GuardLoginDTO
)

data class GuardLoginDTO(
    val id: String,
    val email: String,
    val phone: String,
    val name: String,
    val role: String,
    val areaCity: String,
    val isActive: Boolean,
    val lastLogin: String,
    val message: String

)