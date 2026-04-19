package com.example.flyingfoxtaxirideapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.flyingfoxtaxirideapp.databinding.ActivityDriverDashboardBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class DriverDashboardActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDriverDashboardBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var locationManager: RealtimeLocationManager
    private lateinit var authManager: RealtimeAuthManager
    private var isOnline = false
    private var driverId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDriverDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        locationManager = RealtimeLocationManager.getInstance()
        locationManager.initialize(this)
        authManager = RealtimeAuthManager.getInstance()
        driverId = auth.currentUser?.uid
        
        loadDriverProfile()
        loadDriverAvailability()
        setupClickListeners()
        setupRealTimeFeatures()
    }
    
    private fun setupRealTimeFeatures() {
        // Start location tracking when driver goes online
        lifecycleScope.launch {
            locationManager.isTracking.collect { isTracking ->
                if (isTracking && isOnline) {
                    // Location tracking is active
                    println("📍 Location tracking active")
                } else {
                    // Location tracking is inactive
                    println("📍 Location tracking inactive")
                }
            }
        }
        
        // Monitor online status changes
        lifecycleScope.launch {
            authManager.userProfile.collect { profile ->
                profile?.let {
                    if (it.userType == "driver") {
                        updateDriverStatus(it.isOnline)
                    }
                }
            }
        }
    }

    private fun loadDriverProfile() {
        if (driverId != null) {
            firestore.collection("driverProfiles").document(driverId!!)
                .get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        val driver = document.toObject(DriverProfile::class.java)
                        if (driver != null) {
                            binding.tvWelcome.text = "Welcome, ${driver.name}!"
                        } else {
                            binding.tvWelcome.text = "Welcome, Driver!"
                        }
                    } else {
                        binding.tvWelcome.text = "Welcome, Driver!"
                    }
                }
                .addOnFailureListener {
                    binding.tvWelcome.text = "Welcome, Driver!"
                }
        } else {
            binding.tvWelcome.text = "Welcome, Driver!"
        }
    }

    private fun loadDriverAvailability() {
        if (driverId != null) {
            firestore.collection("drivers").document(driverId!!)
                .get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        isOnline = document.getBoolean("isOnline") ?: false
                        updateAvailabilityUI()
                    } else {
                        // Create driver document if it doesn't exist
                        createDriverDocument()
                    }
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Error loading driver status", Toast.LENGTH_SHORT).show()
                }
        }
    }
    
    private fun createDriverDocument() {
        val driverData = hashMapOf(
            "isOnline" to false,
                "lastSeen" to System.currentTimeMillis(),
            "createdAt" to System.currentTimeMillis()
        )
        
        firestore.collection("drivers").document(driverId!!)
            .set(driverData)
            .addOnSuccessListener {
                updateAvailabilityUI()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error creating driver document", Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun updateAvailabilityUI() {
        if (isOnline) {
            binding.btnToggleAvailability.text = "Go Offline"
            binding.btnToggleAvailability.setBackgroundColor(getColor(android.R.color.holo_red_light))
            binding.tvStatus.text = "Status: Online"
            binding.tvStatus.setTextColor(getColor(android.R.color.holo_green_light))
        } else {
            binding.btnToggleAvailability.text = "Go Online"
            binding.btnToggleAvailability.setBackgroundColor(getColor(android.R.color.holo_green_light))
            binding.tvStatus.text = "Status: Offline"
            binding.tvStatus.setTextColor(getColor(android.R.color.holo_red_light))
        }
    }

    private fun setupClickListeners() {
        binding.btnToggleAvailability.setOnClickListener {
            toggleAvailability()
        }

        binding.btnViewRequests.setOnClickListener {
            val intent = Intent(this, DriverRideRequestsActivity::class.java)
            startActivity(intent)
        }

        binding.btnEarnings.setOnClickListener {
            val intent = Intent(this, DriverEarningsActivity::class.java)
            startActivity(intent)
        }

        binding.btnProfile.setOnClickListener {
            val intent = Intent(this, DriverProfileEditActivity::class.java)
            startActivity(intent)
        }

        binding.btnLogout.setOnClickListener {
            auth.signOut()
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
    
    private fun toggleAvailability() {
        if (driverId == null) {
            Toast.makeText(this, "Driver ID not found", Toast.LENGTH_SHORT).show()
            return
        }
        
        val newStatus = !isOnline
        
        // Update online status using real-time auth manager
        authManager.updateUserProfile(
            mapOf(
                "isOnline" to newStatus,
                "lastSeen" to System.currentTimeMillis()
            )
        ) { success, error ->
            if (success) {
                isOnline = newStatus
                updateAvailabilityUI()
                
                // Start/stop location tracking based on online status
                if (isOnline) {
                    locationManager.startLocationTracking(this, driverId!!, "driver")
                    Toast.makeText(this, "You are now online and available for rides!", Toast.LENGTH_SHORT).show()
                } else {
                    locationManager.stopLocationTracking()
                    Toast.makeText(this, "You are now offline", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Failed to update availability: $error", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun updateDriverStatus(isOnline: Boolean) {
        this.isOnline = isOnline
        updateAvailabilityUI()
        
        if (isOnline) {
            locationManager.startLocationTracking(this, driverId ?: "", "driver")
        } else {
            locationManager.stopLocationTracking()
        }
    }
}
