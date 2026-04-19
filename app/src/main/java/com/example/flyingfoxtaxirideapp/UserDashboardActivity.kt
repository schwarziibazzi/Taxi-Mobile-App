package com.example.flyingfoxtaxirideapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.flyingfoxtaxirideapp.databinding.ActivityUserDashboardBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class UserDashboardActivity : AppCompatActivity() {
    private lateinit var binding: ActivityUserDashboardBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var locationManager: RealtimeLocationManager
    private lateinit var rideTracker: RealtimeRideTracker
    private lateinit var authManager: RealtimeAuthManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUserDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        locationManager = RealtimeLocationManager.getInstance()
        locationManager.initialize(this)
        rideTracker = RealtimeRideTracker.getInstance()
        authManager = RealtimeAuthManager.getInstance()
        
        loadUserProfile()
        setupClickListeners()
        setupRealTimeFeatures()
        checkForActiveRide()
    }
    
    private fun setupRealTimeFeatures() {
        // Start location tracking for passengers
        val userId = auth.currentUser?.uid ?: ""
        if (userId.isNotEmpty()) {
            locationManager.startLocationTracking(this, userId, "user")
        }
        
        // Monitor for active rides
        lifecycleScope.launch {
            rideTracker.rideStatus.collect { rideStatus ->
                rideStatus?.let { status ->
                    if (status.status != "completed" && status.status != "cancelled") {
                        showActiveRideNotification(status)
                    }
                }
            }
        }
    }
    
    private fun checkForActiveRide() {
        val userId = auth.currentUser?.uid ?: ""
        if (userId.isNotEmpty()) {
            // Check for active rides
            firestore.collection("rides")
                .whereEqualTo("passengerId", userId)
                .whereIn("status", listOf("pending", "accepted", "in_progress"))
                .limit(1)
                .get()
                .addOnSuccessListener { documents ->
                    if (!documents.isEmpty) {
                        val rideDoc = documents.documents[0]
                        val rideId = rideDoc.id
                        showActiveRideDialog(rideId)
                    }
                }
        }
    }
    
    private fun showActiveRideDialog(rideId: String) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("🚗 Active Ride Found")
            .setMessage("You have an active ride. Would you like to track it?")
            .setPositiveButton("Track Ride") { _, _ ->
                try {
                    val intent = Intent(this, RealtimeRideTrackingActivity::class.java)
                    intent.putExtra("rideId", rideId)
                    intent.putExtra("isDriver", false)
                    startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(this, "Error opening ride tracking: ${e.message}", Toast.LENGTH_SHORT).show()
                    println("Error opening RealtimeRideTrackingActivity: ${e.message}")
                }
            }
            .setNegativeButton("Later", null)
            .show()
    }
    
    private fun showActiveRideNotification(rideStatus: RideStatus) {
        // Show active ride notification
        println("Active Ride: ${rideStatus.status.replace("_", " ").uppercase()}")
        
        // You can add UI elements to your layout if needed
        // For now, we'll just log the status
    }

    private fun loadUserProfile() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            firestore.collection("users").document(currentUser.uid)
                .get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        val name = document.getString("name") ?: "Passenger"
                        binding.tvWelcome.text = "Welcome, $name!"
                    } else {
                        binding.tvWelcome.text = "Welcome, Passenger!"
                    }
                }
                .addOnFailureListener {
                    binding.tvWelcome.text = "Welcome, Passenger!"
                }
        } else {
            binding.tvWelcome.text = "Welcome, Passenger!"
        }
    }

    private fun setupClickListeners() {
        binding.btnBookRide.setOnClickListener {
            val intent = Intent(this, RideBookingActivity::class.java)
            startActivity(intent)
        }

        binding.btnSelectDriver.setOnClickListener {
            val intent = Intent(this, PassengerSelectDriverActivity::class.java)
            startActivity(intent)
        }

        binding.btnViewDrivers.setOnClickListener {
            val intent = Intent(this, PassengerViewDriversActivity::class.java)
            startActivity(intent)
        }

        binding.btnRideHistory.setOnClickListener {
            val intent = Intent(this, PassengerRideHistoryActivity::class.java)
            startActivity(intent)
        }

        binding.btnProfile.setOnClickListener {
            val intent = Intent(this, PassengerProfileActivity::class.java)
            startActivity(intent)
        }

        binding.btnLogout.setOnClickListener {
            auth.signOut()
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
}
