package com.lhriskmanagementsecurity.data.remote.model

// Step 1 → Request OTP
data class RequestOtpResponse(
    val message: String
)

// Step 2 → Change password with OTP
data class ChangePasswordFinalRequest(
    val otp: String,
    val newPassword: String
)

data class ChangePasswordFinalResponse(
    val message: String
)
