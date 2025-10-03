package com.lhriskmanagementsecurity.data.repo

import com.lhriskmanagementsecurity.data.remote.ApiClient
import com.lhriskmanagementsecurity.data.remote.AuthApi
import com.lhriskmanagementsecurity.data.remote.model.GuardProfile
import com.lhriskmanagementsecurity.data.remote.model.ProfileResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ProfileRepository(
    private val api: AuthApi = ApiClient.create(AuthApi::class.java)
) {
    sealed class Result {
        data class Success(val data: GuardProfile) : Result()
        data class Error(val message: String, val code: Int? = null) : Result()
    }

    suspend fun loadProfile(): Result = withContext(Dispatchers.IO) {
        return@withContext try {
            val res = api.getProfile()
            if (res.isSuccessful) {
                val body: ProfileResponse? = res.body()
                if (body != null) {
                    val g = body.guard
                    val s = body.statistics
                    Result.Success(
                        GuardProfile(
                            id = g.id,
                            email = g.email,
                            name = g.name,
                            role = g.role,
                            isActive = g.isActive,
                            createdAt = g.createdAt,
                            lastLoginAt = g.lastLoginAt,
                            todayScans = s.todayScans,
                            totalScans = s.totalScans
                        )
                    )
                } else {
                    Result.Error("Empty profile response", res.code())
                }
            } else {
                Result.Error(res.errorBody()?.string()?.take(400) ?: "Profile fetch failed", res.code())
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }
}
