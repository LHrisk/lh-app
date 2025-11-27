package com.lhriskmanagementsecurity.auth

import android.content.Context
import android.util.Base64
import android.util.Log
import org.json.JSONObject

object TokenManager {
    private const val PREFS = "auth_prefs"
    private const val KEY_ACCESS = "access_token"
    private const val KEY_REFRESH = "refresh_token"
    private const val KEY_ROLES = "user_roles_csv"

    private lateinit var appCtx: Context

    // ✅ Fix: prefs getter
    private val prefs get() =
        appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun init(context: Context) {
        appCtx = context.applicationContext
    }

    fun saveTokens(access: String?, refresh: String? = null) {
        if (!::appCtx.isInitialized) return
        prefs.edit().putString(KEY_ACCESS, access).apply()
        if (refresh != null) prefs.edit().putString(KEY_REFRESH, refresh).apply()

        Log.d("TokenManager", "Tokens saved. access=${access?.take(12)}...")
    }

    // ---------- FCM TOKEN ----------
    fun saveFcmToken(token: String) {
        prefs.edit().putString("fcm_token", token).apply()
    }

    fun getFcmToken(): String? {
        return prefs.getString("fcm_token", null)
    }

    // ---------- ACCESS / REFRESH ----------
    fun getAccessToken(): String? {
        if (!::appCtx.isInitialized) return null
        return prefs.getString(KEY_ACCESS, null)
    }

    fun getRefreshToken(): String? {
        if (!::appCtx.isInitialized) return null
        return prefs.getString(KEY_REFRESH, null)
    }

    // ---------- ROLES ----------
    fun saveRoles(roles: List<String>) {
        if (!::appCtx.isInitialized) return
        val csv = roles.joinToString(",") { it.trim() }
        prefs.edit().putString(KEY_ROLES, csv).apply()
        Log.d("TokenManager", "Roles saved: $csv")
    }

    fun getRoles(): List<String> {
        if (!::appCtx.isInitialized) return emptyList()
        val csv = prefs.getString(KEY_ROLES, null)
        return csv?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
    }

    fun hasRole(vararg wanted: String): Boolean {
        val mine = getRoles().map { it.lowercase() }.toSet()
        return wanted.any { it.lowercase() in mine }
    }

    fun getPrimaryRole(): String? = getRoles().firstOrNull()

    // Extract roles from JWT
    fun extractRolesFromAccessToken(access: String): List<String> {
        return try {
            val parts = access.split(".")
            if (parts.size < 2) return emptyList()

            val payloadJson = String(Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP))
            val payload = JSONObject(payloadJson)

            when {
                payload.has("roles") && payload.get("roles") is org.json.JSONArray -> {
                    val arr = payload.getJSONArray("roles")
                    (0 until arr.length()).mapNotNull { arr.optString(it, null) }
                }
                payload.has("roles") -> listOf(payload.getString("roles"))
                payload.has("authorities") && payload.get("authorities") is org.json.JSONArray -> {
                    val arr = payload.getJSONArray("authorities")
                    (0 until arr.length()).mapNotNull { arr.optString(it, null) }
                }
                payload.has("role") -> listOf(payload.getString("role"))
                else -> emptyList()
            }
        } catch (e: Exception) {
            Log.e("TokenManager", "Failed to extract roles: ${e.message}")
            emptyList()
        }
    }

    fun clear() {
        if (!::appCtx.isInitialized) return
        prefs.edit().clear().apply()
        Log.d("TokenManager", "Tokens cleared.")
    }
}
