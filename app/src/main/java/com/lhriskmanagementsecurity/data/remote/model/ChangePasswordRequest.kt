import retrofit2.http.PUT

data class ChangePasswordRequest(
    val userEmail: String?,
    val userPhone: String?,
    val newPassword: String
)

data class ChangePasswordResponse(
    val message: String
)

