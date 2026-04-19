package com.example.flyingfoxtaxirideapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    
    private lateinit var authManager: RealtimeAuthManager
    private lateinit var locationManager: RealtimeLocationManager
    private lateinit var offlineManager: OfflineSupportManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        try {
            // Initialize all real-time services
            initializeRealTimeServices()
            
            // Check authentication status and navigate accordingly
            checkAuthenticationStatus()
        } catch (e: Exception) {
            Toast.makeText(this, "App initialization error: ${e.message}", Toast.LENGTH_LONG).show()
            println("App initialization error: ${e.message}")
            e.printStackTrace()
            // Navigate to login as fallback
            navigateToLogin()
        }
    }
    
    private fun initializeRealTimeServices() {
        try {
            // Initialize authentication manager
            authManager = RealtimeAuthManager.getInstance()
            authManager.initialize(this)
            
            // Initialize location manager
            locationManager = RealtimeLocationManager.getInstance()
            locationManager.initialize(this)
            
            // Initialize offline support
            offlineManager = OfflineSupportManager.getInstance()
            offlineManager.initialize(this)
            
            Toast.makeText(this, "Real-time services initialized", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Error initializing services: ${e.message}", Toast.LENGTH_LONG).show()
            println("Error initializing real-time services: ${e.message}")
            e.printStackTrace()
            // Navigate to login as fallback
            navigateToLogin()
        }
    }
    
    private fun checkAuthenticationStatus() {
        try {
            lifecycleScope.launch {
                authManager.authState.collect { authState ->
                    when (authState) {
                        is AuthState.Loading -> {
                            // Show loading screen
                            Toast.makeText(this@MainActivity, "Loading...", Toast.LENGTH_SHORT).show()
                        }
                        is AuthState.SignedIn -> {
                            // User is signed in, navigate to appropriate dashboard
                            navigateToDashboard(authState.userProfile.userType)
                        }
                        is AuthState.SignedOut -> {
                            // User is not signed in, go to login
                            navigateToLogin()
                        }
                        is AuthState.Error -> {
                            // Show error and go to login
                            Toast.makeText(this@MainActivity, "Authentication error: ${authState.message}", Toast.LENGTH_SHORT).show()
                            navigateToLogin()
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error checking authentication: ${e.message}", Toast.LENGTH_SHORT).show()
            println("Error checking authentication: ${e.message}")
            e.printStackTrace()
            // Navigate to login as fallback
            navigateToLogin()
        }
    }
    
    private fun navigateToDashboard(userType: String) {
        val intent = when (userType) {
            "user" -> Intent(this, UserDashboardActivity::class.java)
            "driver" -> Intent(this, DriverDashboardActivity::class.java)
            "admin" -> Intent(this, AdminDashboardActivity::class.java)
            else -> Intent(this, LoginActivity::class.java)
        }
        startActivity(intent)
        finish()
    }
    
    private fun navigateToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        startActivity(intent)
        finish()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // Clean up resources
        try {
            if (::offlineManager.isInitialized) {
                offlineManager.destroy()
            }
        } catch (e: Exception) {
            println("Error cleaning up offline manager: ${e.message}")
        }
    }
}