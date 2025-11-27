package com.lhriskmanagementsecurity.data.remote

import com.lhriskmanagementsecurity.data.remote.model.GuardLoginModal
import com.lhriskmanagementsecurity.data.remote.model.GuardLoginResponse
import com.lhriskmanagementsecurity.data.remote.model.ProfileResponse
import com.lhriskmanagementsecurity.data.remote.model.TokenResponse
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface AuthApi {

    @FormUrlEncoded
    @POST("auth/login")
    suspend fun login(
        @Field("username") username: String,
        @Field("password") password: String
    ): Response<TokenResponse>
    // If your server returns a non-standard body, temporarily switch to:
    // suspend fun login(@Field("username") username: String, @Field("password") password: String): Response<ResponseBody>

    @GET("guard/profile")
    suspend fun getProfile(): retrofit2.Response<ProfileResponse>

    @POST("auth/guard-login")
    suspend fun guard_login(
        @Body body: GuardLoginModal
    ): Response<GuardLoginResponse>


}

