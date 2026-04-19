package com.example.flyingfoxtaxirideapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.flyingfoxtaxirideapp.databinding.ActivityRideBookingBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.util.*


class RideBookingActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRideBookingBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var locationManager: RealtimeLocationManager
    private lateinit var offlineManager: OfflineSupportManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRideBookingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        locationManager = RealtimeLocationManager.getInstance()
        locationManager.initialize(this)
        offlineManager = OfflineSupportManager.getInstance()
        
        setupClickListeners()
        setupLocationTracking()
    }
    
    private fun setupLocationTracking() {
        val userId = auth.currentUser?.uid ?: ""
        if (userId.isNotEmpty()) {
            locationManager.startLocationTracking(this, userId, "user")
        }
    }

    private fun setupClickListeners() {
        binding.btnBookRide.setOnClickListener {
            val pickupLocation = binding.etPickupLocation.text.toString().trim()
            val destination = binding.etDestination.text.toString().trim()
            val fare = binding.etFare.text.toString().trim()

            if (pickupLocation.isEmpty() || destination.isEmpty()) {
                Toast.makeText(this, "Please fill in pickup and destination", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Calculate distance and fare automatically
            val distance = calculateDistance(pickupLocation, destination)
            val estimatedTime = calculateEstimatedTime(pickupLocation, destination)
            val calculatedFare = FareCalculator.calculateFare(distance, estimatedTime)
            
            // Update UI with calculated values
            binding.tvDistance.text = String.format("%.1f km", distance)
            binding.tvEstimatedTime.text = "${estimatedTime} min"
            binding.etFare.setText(String.format("%.2f", calculatedFare))
            
            bookRide(pickupLocation, destination, calculatedFare)
        }

        binding.btnBack.setOnClickListener {
            finish()
        }
    }

    private fun bookRide(pickupLocation: String, destination: String, fare: Double) {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show()
            return
        }

        // Get passenger details from Firestore
        firestore.collection("users").document(currentUser.uid)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val userData = document.data
                    val passengerName = userData?.get("name")?.toString() ?: "Unknown"
                    val passengerPhone = userData?.get("phone")?.toString() ?: ""

                    val rideId = UUID.randomUUID().toString()
                    val distance = calculateDistance(pickupLocation, destination)
                    val estimatedTime = calculateEstimatedTime(pickupLocation, destination)

                    // Create ride data for real-time tracking
                    val rideData = mapOf(
                        "rideId" to rideId,
                        "passengerId" to currentUser.uid,
                        "passengerName" to passengerName,
                        "passengerPhone" to passengerPhone,
                        "pickupLocation" to pickupLocation,
                        "destination" to destination,
                        "fare" to fare,
                        "distance" to distance,
                        "estimatedTime" to estimatedTime,
                        "status" to "pending",
                        "createdAt" to System.currentTimeMillis(),
                        "requestedAt" to System.currentTimeMillis()
                    )

                    // Use offline support for reliability
                    offlineManager.createRideOffline(rideData)
                    
                    Toast.makeText(this, "Ride request sent successfully!", Toast.LENGTH_SHORT).show()
                    
                    // Notify nearby drivers
                    notifyNearbyDrivers(rideId, pickupLocation, destination, fare)
                    
                    // Start real-time ride tracking
                    startRealtimeTracking(rideId)
                    
                } else {
                    Toast.makeText(this, "User data not found", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error getting user data: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun startRealtimeTracking(rideId: String) {
        val intent = Intent(this, RealtimeRideTrackingActivity::class.java)
        intent.putExtra("rideId", rideId)
        intent.putExtra("isDriver", false)
        startActivity(intent)
        finish()
    }

    private fun calculateDistance(pickup: String, destination: String): Double {
        // For demo purposes, we'll use a random distance between 1-20 km
        // In a real app, you would use Google Maps API to get actual distance
        return (1..20).random().toDouble()
    }

    private fun calculateEstimatedTime(pickup: String, destination: String): Int {
        val distance = calculateDistance(pickup, destination)
        return FareCalculator.calculateEstimatedTime(distance)
    }

    private fun notifyNearbyDrivers(rideId: String, pickupLocation: String, destination: String, fare: Double) {
        // Get current location for nearby driver search
        val currentLocation = locationManager.currentLocation.value
        if (currentLocation != null) {
            // Find nearby drivers within 10km radius
            locationManager.getNearbyDrivers(
                currentLocation.latitude,
                currentLocation.longitude,
                10.0
            ) { nearbyDrivers ->
                for (driver in nearbyDrivers) {
                    // Send push notification to driver
                    sendDriverNotification(driver.userId, rideId, pickupLocation, destination, fare)
                }
            }
        } else {
            // Fallback: notify all available drivers
            firestore.collection("driverProfiles")
                .whereEqualTo("isAvailable", true)
                .get()
                .addOnSuccessListener { documents ->
                    for (document in documents) {
                        val driver = document.toObject(DriverProfile::class.java)
                        sendDriverNotification(driver.driverId, rideId, pickupLocation, destination, fare)
                    }
                }
        }
    }
    
    private fun sendDriverNotification(driverId: String, rideId: String, pickupLocation: String, destination: String, fare: Double) {
        // In a real app, you would send push notification via Firebase Cloud Messaging
        // For now, we'll update the driver's ride requests in Firestore
        val notificationData = mapOf(
            "rideId" to rideId,
            "pickupLocation" to pickupLocation,
            "destination" to destination,
            "fare" to fare,
            "timestamp" to System.currentTimeMillis(),
            "type" to "ride_request"
        )
        
        firestore.collection("driverNotifications").document(driverId)
            .collection("notifications").document(rideId)
            .set(notificationData)
            .addOnSuccessListener {
                println("Notification sent to driver: $driverId")
            }
    }
}
