package com.lhriskmanagementsecurity.auth

import android.util.Base64
import org.json.JSONObject

object JwtUtils {
    /** true if token is missing/malformed/expired (with small leeway). */
    fun isExpired(rawToken: String?, leewaySeconds: Long = 30): Boolean {
        if (rawToken.isNullOrBlank()) return true
        val token = rawToken.removePrefix("Bearer ").trim()
        val parts = token.split('.')
        if (parts.size < 2) return true
        return try {
            val payload = String(Base64.decode(parts[1],
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING))
            val exp = JSONObject(payload).optLong("exp", 0L)
            if (exp == 0L) true else (System.currentTimeMillis() / 1000) >= (exp - leewaySeconds)
        } catch (_: Exception) { true }
    }
}
