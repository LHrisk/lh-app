package com.lhriskmanagementsecurity.Activity

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.lhriskmanagementsecurity.Network.NoInternetDialog
import com.lhriskmanagementsecurity.MyApplication
import com.lhriskmanagementsecurity.auth.TokenManager
import kotlinx.coroutines.launch

abstract class BaseActivity : AppCompatActivity() {

    private var noInternetDialog: NoInternetDialog? = null

    private val app by lazy { application as MyApplication }
    private val monitor by lazy { app.networkMonitor }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        noInternetDialog = NoInternetDialog(this) {
            // Retry action: you can re-check or refire your API call here
            if (monitor.checkNow()) {
                noInternetDialog?.dismiss()
            }
        }

        // Observe changes safely with lifecycle
        lifecycleScope.launch {
            monitor.isOnline.collect { online ->
                if (online) {
                    noInternetDialog?.dismiss()
                } else {
                    noInternetDialog?.show()
                }
            }
        }
    }

    override fun onDestroy() {
        noInternetDialog?.dismiss()
        noInternetDialog = null
        super.onDestroy()
    }

    // ✅ Function to get all roles saved in TokenManager
    protected fun getUserRoles(): List<String> = TokenManager.getRoles()

    // ✅ Function to get the primary role (first one, or null if none)
    protected fun getPrimaryRole(): String? = TokenManager.getPrimaryRole()

    // ✅ Optional: check if user has a specific role
    protected fun hasRole(vararg roles: String): Boolean = TokenManager.hasRole(*roles)
}
