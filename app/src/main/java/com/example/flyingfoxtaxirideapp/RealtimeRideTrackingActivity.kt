package com.example.flyingfoxtaxirideapp

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import com.example.flyingfoxtaxirideapp.databinding.ActivityRealtimeRideTrackingBinding
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.*
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class RealtimeRideTrackingActivity : AppCompatActivity(), OnMapReadyCallback {
    
    private lateinit var binding: ActivityRealtimeRideTrackingBinding
    private lateinit var rideTracker: RealtimeRideTracker
    private lateinit var locationManager: RealtimeLocationManager
    private lateinit var messagingManager: RealtimeMessagingManager
    
    private var googleMap: GoogleMap? = null
    private var driverMarker: Marker? = null
    private var passengerMarker: Marker? = null
    private var routePolyline: Polyline? = null
    
    private var rideId: String = ""
    private var isDriver: Boolean = false
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        try {
            binding = ActivityRealtimeRideTrackingBinding.inflate(layoutInflater)
            setContentView(binding.root)
            
            rideId = intent.getStringExtra("rideId") ?: ""
            isDriver = intent.getBooleanExtra("isDriver", false)
            
            if (rideId.isEmpty()) {
                Toast.makeText(this, "Ride ID not found", Toast.LENGTH_SHORT).show()
                finish()
                return
            }
            
            initializeManagers()
            setupMap()
            setupClickListeners()
            startTracking()
            
        } catch (e: Exception) {
            Toast.makeText(this, "Error initializing ride tracking: ${e.message}", Toast.LENGTH_LONG).show()
            println("Error in RealtimeRideTrackingActivity onCreate: ${e.message}")
            e.printStackTrace()
            finish()
        }
    }
    
    private fun initializeManagers() {
        rideTracker = RealtimeRideTracker.getInstance()
        locationManager = RealtimeLocationManager.getInstance()
        locationManager.initialize(this)
        messagingManager = RealtimeMessagingManager.getInstance()
    }
    
    private fun setupMap() {
        try {
            val mapFragment = SupportMapFragment.newInstance()
            supportFragmentManager.beginTransaction()
                .replace(R.id.map_container, mapFragment)
                .commit()
            mapFragment.getMapAsync(this)
        } catch (e: Exception) {
            Toast.makeText(this, "Error setting up map: ${e.message}", Toast.LENGTH_SHORT).show()
            println("Error setting up map: ${e.message}")
            e.printStackTrace()
        }
    }
    
    override fun onMapReady(map: GoogleMap) {
        try {
            googleMap = map
            
            // Enable location features
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                map.isMyLocationEnabled = true
                map.uiSettings.isMyLocationButtonEnabled = true
            }
            
            // Set up map styling
            map.uiSettings.isZoomControlsEnabled = true
            map.uiSettings.isCompassEnabled = true
            
            println("Map is ready and configured")
        } catch (e: Exception) {
            Toast.makeText(this, "Error configuring map: ${e.message}", Toast.LENGTH_SHORT).show()
            println("Error configuring map: ${e.message}")
            e.printStackTrace()
        }
    }
    
    private fun setupClickListeners() {
        try {
            binding.btnSendMessage.setOnClickListener {
                val message = binding.etMessage.text.toString().trim()
                if (message.isNotEmpty()) {
                    sendMessage(message)
                    binding.etMessage.text.clear()
                }
            }
            
            binding.btnSendLocation.setOnClickListener {
                sendLocationMessage()
            }
            
            binding.btnCallDriver.setOnClickListener {
                // Implement calling functionality
                Toast.makeText(this, "Calling driver...", Toast.LENGTH_SHORT).show()
            }
            
            if (isDriver) {
                binding.btnAcceptRide.setOnClickListener {
                    acceptRide()
                }
                
                binding.btnStartRide.setOnClickListener {
                    startRide()
                }
                
                binding.btnCompleteRide.setOnClickListener {
                    completeRide()
                }
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error setting up click listeners: ${e.message}", Toast.LENGTH_SHORT).show()
            println("Error setting up click listeners: ${e.message}")
            e.printStackTrace()
        }
    }
    
    private fun startTracking() {
        // Start tracking ride status
        rideTracker.startTrackingRide(rideId)
        
        // Start location tracking
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
        val userType = if (isDriver) "driver" else "user"
        locationManager.startLocationTracking(this, userId, userType)
        
        // Start chat
        messagingManager.startChat(rideId)
        
        // Observe ride status changes
        lifecycleScope.launch {
            rideTracker.rideStatus.collect { rideStatus ->
                rideStatus?.let { updateRideStatus(it) }
            }
        }
        
        // Observe driver location
        lifecycleScope.launch {
            rideTracker.driverLocation.collect { driverLocation ->
                driverLocation?.let { updateDriverLocation(it) }
            }
        }
        
        // Observe estimated arrival
        lifecycleScope.launch {
            rideTracker.estimatedArrival.collect { estimatedArrival ->
                estimatedArrival?.let { updateEstimatedArrival(it) }
            }
        }
        
        // Observe messages
        lifecycleScope.launch {
            messagingManager.messages.collect { messages ->
                updateMessages(messages)
            }
        }
    }
    
    private fun updateRideStatus(rideStatus: RideStatus) {
        try {
            binding.tvRideStatus.text = "Status: ${rideStatus.status.replace("_", " ").uppercase()}"
            binding.tvDriverName.text = "Driver: ${rideStatus.driverName}"
            binding.tvFare.text = "Fare: K${String.format("%.2f", rideStatus.fare)}"
            
            // Update UI based on status
            when (rideStatus.status) {
                "pending" -> {
                    binding.btnAcceptRide.visibility = if (isDriver) android.view.View.VISIBLE else android.view.View.GONE
                    binding.btnStartRide.visibility = android.view.View.GONE
                    binding.btnCompleteRide.visibility = android.view.View.GONE
                }
                "accepted" -> {
                    binding.btnAcceptRide.visibility = android.view.View.GONE
                    binding.btnStartRide.visibility = if (isDriver) android.view.View.VISIBLE else android.view.View.GONE
                    binding.btnCompleteRide.visibility = android.view.View.GONE
                }
                "in_progress" -> {
                    binding.btnAcceptRide.visibility = android.view.View.GONE
                    binding.btnStartRide.visibility = android.view.View.GONE
                    binding.btnCompleteRide.visibility = if (isDriver) android.view.View.VISIBLE else android.view.View.GONE
                }
                "completed" -> {
                    binding.btnAcceptRide.visibility = android.view.View.GONE
                    binding.btnStartRide.visibility = android.view.View.GONE
                    binding.btnCompleteRide.visibility = android.view.View.GONE
                    binding.tvRideStatus.text = "Ride Completed!"
                }
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error updating ride status: ${e.message}", Toast.LENGTH_SHORT).show()
            println("Error updating ride status: ${e.message}")
            e.printStackTrace()
        }
    }
    
    private fun updateDriverLocation(driverLocation: DriverLocation) {
        try {
            val driverLatLng = LatLng(driverLocation.latitude, driverLocation.longitude)
            
            // Update or create driver marker
            if (driverMarker == null) {
                driverMarker = googleMap?.addMarker(
                    MarkerOptions()
                        .position(driverLatLng)
                        .title("Driver")
                        .snippet("Speed: ${String.format("%.1f", driverLocation.speed)} km/h")
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE))
                )
            } else {
                driverMarker?.position = driverLatLng
            }
            
            // Move camera to show driver location
            googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(driverLatLng, 15f))
            
            // Update distance and ETA
            val currentLocation = locationManager.currentLocation.value
            if (currentLocation != null) {
                val distance = locationManager.calculateDistance(
                    currentLocation.latitude, currentLocation.longitude,
                    driverLocation.latitude, driverLocation.longitude
                )
                binding.tvDistance.text = "Distance: ${String.format("%.1f", distance)} km"
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error updating driver location: ${e.message}", Toast.LENGTH_SHORT).show()
            println("Error updating driver location: ${e.message}")
            e.printStackTrace()
        }
    }
    
    private fun updateEstimatedArrival(estimatedArrival: Long) {
        try {
            val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
            val arrivalTime = formatter.format(Date(estimatedArrival))
            binding.tvEstimatedArrival.text = "ETA: $arrivalTime"
        } catch (e: Exception) {
            Toast.makeText(this, "Error updating ETA: ${e.message}", Toast.LENGTH_SHORT).show()
            println("Error updating ETA: ${e.message}")
            e.printStackTrace()
        }
    }
    
    private fun updateMessages(messages: List<ChatMessage>) {
        try {
            // Update chat messages in the UI
            val messageText = messages.joinToString("\n") { message ->
                "${message.senderName}: ${message.message}"
            }
            binding.tvMessages.text = messageText
        } catch (e: Exception) {
            Toast.makeText(this, "Error updating messages: ${e.message}", Toast.LENGTH_SHORT).show()
            println("Error updating messages: ${e.message}")
            e.printStackTrace()
        }
    }
    
    private fun sendMessage(message: String) {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser != null) {
            val userName = "You" // In real app, get from user profile
            messagingManager.sendMessage(rideId, currentUser.uid, userName, message)
        }
    }
    
    private fun sendLocationMessage() {
        val currentLocation = locationManager.currentLocation.value
        if (currentLocation != null) {
            val currentUser = FirebaseAuth.getInstance().currentUser
            if (currentUser != null) {
                val userName = "You"
                messagingManager.sendLocationMessage(
                    rideId, currentUser.uid, userName,
                    currentLocation.latitude, currentLocation.longitude
                )
            }
        } else {
            Toast.makeText(this, "Location not available", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun acceptRide() {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser != null) {
            rideTracker.assignDriver(
                rideId, currentUser.uid, "Driver Name", "1234567890", "Toyota Camry"
            )
        }
    }
    
    private fun startRide() {
        rideTracker.startRide(rideId)
        messagingManager.sendRideUpdateMessage(rideId, "ride_started")
    }
    
    private fun completeRide() {
        rideTracker.completeRide(rideId)
        messagingManager.sendRideUpdateMessage(rideId, "ride_completed")
    }
    
    override fun onDestroy() {
        super.onDestroy()
        rideTracker.stopTracking()
        locationManager.stopLocationTracking()
        messagingManager.stopChat()
    }
}
