package com.lhriskmanagementsecurity.data.repo

import com.lhriskmanagementsecurity.data.remote.ApiClient
import com.lhriskmanagementsecurity.data.remote.AuthApi
import com.lhriskmanagementsecurity.data.remote.model.GuardLoginModal
import com.lhriskmanagementsecurity.data.remote.model.GuardLoginResponse
import com.lhriskmanagementsecurity.data.remote.model.TokenResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException

class AuthRepository(
    private val api: AuthApi = ApiClient.create(AuthApi::class.java)
) {

    sealed class Result {
        data class Success(val data: TokenResponse) : Result()
        data class Error(val message: String, val code: Int? = null) : Result()
    }

    suspend fun login(username: String, password: String): Result = withContext(Dispatchers.IO) {
        return@withContext try {
            val res = api.login(username, password)
            if (res.isSuccessful) {
                val body = res.body()
                if (body != null) Result.Success(body)
                else Result.Error("Empty response body", res.code())
            } else {
                // Try to parse server error text
                val errText = res.errorBody()?.string()?.take(500)
                Result.Error(errText ?: "Login failed", res.code())
            }
        } catch (e: HttpException) {
            Result.Error("HTTP ${e.code()}: ${e.message()}", e.code())
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }


    sealed class LoginResult {
        data class Success(val data: GuardLoginResponse) : LoginResult()
        data class Error(val message: String, val code: Int? = null) : LoginResult()
    }

    suspend fun guard_login(login_modal: GuardLoginModal): LoginResult = withContext(Dispatchers.IO) {
        return@withContext try {
            val res = api.guard_login(login_modal)
            if (res.isSuccessful) {
                val body = res.body()
                if (body != null) LoginResult.Success(body)
                else LoginResult.Error("Empty response body", res.code())
            } else {
                // Try to parse server error text
                val errText = res.errorBody()?.string()?.take(500)
                LoginResult.Error(errText ?: "Login failed", res.code())
            }
        } catch (e: HttpException) {
            LoginResult.Error("HTTP ${e.code()}: ${e.message()}", e.code())
        } catch (e: Exception) {
            LoginResult.Error(e.message ?: "Network error")
        }
    }
}
