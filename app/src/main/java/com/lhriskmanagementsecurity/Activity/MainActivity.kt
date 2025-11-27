package com.lhriskmanagementsecurity.Activity

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.lhriskmanagementsecurity.R
import com.lhriskmanagementsecurity.auth.JwtUtils
import com.lhriskmanagementsecurity.auth.TokenManager
import com.lhriskmanagementsecurity.databinding.ActivityMainBinding

class MainActivity : BaseActivity() {

    private lateinit var navHostFragment: NavHostFragment
    private lateinit var navController: NavController
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 2000)
        }


        val token = TokenManager.getAccessToken()
        val role = getPrimaryRole()
        Log.d("Role", "onCreate: $role")
        val expired = JwtUtils.isExpired(token)

        if (token.isNullOrBlank() || expired) {
            // wipe stale tokens and go to Login
            try { TokenManager.clear() } catch (_: Exception) {}
            startActivity(Intent(this, LoginActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            })
            finish()
            return
        }

        setContentView(binding.root)

        navHostFragment = supportFragmentManager.findFragmentById(R.id.navHostFragment) as NavHostFragment
        navController = navHostFragment.navController

        val navGraph = navController.navInflater.inflate(R.navigation.dashboard_nav_graph)
        if (role == "GAURD") {
            navGraph.setStartDestination(R.id.employeeDashboardFragment)
        }
        else if (role == "SUPERVISOR") {
            navGraph.setStartDestination(R.id.supervisorDashboardFragment)
        }
        else if (role == "ADMIN") {
            navGraph.setStartDestination(R.id.adminDashboardFragment)
        }
        else if (role == "SUPER_ADMIN"){
            navGraph.setStartDestination(R.id.superAdminDashboardFragment)
        }
        else {
            navGraph.setStartDestination(R.id.employeeDashboardFragment)
        }
        navController.graph = navGraph


        binding.bottomNav.setupWithNavController(navController)
        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.dashboard -> {
                    if (role == "GAURD") {
                        navController.navigate(R.id.employeeDashboardFragment)
                        true
                    } else if(role == "SUPERVISOR") {
                        navController.navigate(R.id.supervisorDashboardFragment)
                        true
                    }else if (role == "ADMIN") {
                        navController.navigate(R.id.adminDashboardFragment)
                        true
                    }
                    else{
                        false
                    }
                }
                R.id.settings  -> { navController.navigate(R.id.settingsFragment); true }
                else -> false
            }
        }
    }
}
