package com.example.flyingfoxtaxirideapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.flyingfoxtaxirideapp.databinding.ActivityDriverRideRequestsBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.launch

class DriverRideRequestsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDriverRideRequestsBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var rideRequestAdapter: RideRequestAdapter
    private lateinit var rideTracker: RealtimeRideTracker
    private val rideRequestsList = mutableListOf<RideRequest>()
    private var rideRequestsListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDriverRideRequestsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        rideTracker = RealtimeRideTracker.getInstance()
        setupRecyclerView()
        setupRealTimeListeners()
        setupClickListeners()
    }
    
    private fun setupRealTimeListeners() {
        // Listen for real-time ride requests
        rideRequestsListener = firestore.collection("rideRequests")
            .whereEqualTo("status", "pending")
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    Toast.makeText(this, "Error listening to ride requests: ${exception.message}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }
                
                if (snapshot != null) {
                    rideRequestsList.clear()
                    
                    for (document in snapshot) {
                        try {
                            val rideRequest = document.toObject(RideRequest::class.java)
                            rideRequest.rideId = document.id
                            rideRequestsList.add(rideRequest)
                        } catch (e: Exception) {
                            println("Error parsing ride request: ${e.message}")
                        }
                    }
                    
                    // Sort by distance (shortest first) then by timestamp
                    rideRequestsList.sortWith(compareBy<RideRequest> { it.distance }.thenByDescending { it.requestedAt })
                    
                    rideRequestAdapter.notifyDataSetChanged()
                    
                    if (rideRequestsList.isEmpty()) {
                        binding.tvNoRequests.visibility = android.view.View.VISIBLE
                    } else {
                        binding.tvNoRequests.visibility = android.view.View.GONE
                    }
                    
                    // Show notification for new requests
                    if (rideRequestsList.isNotEmpty()) {
                        showNewRequestNotification()
                    }
                }
            }
    }
    
    private fun showNewRequestNotification() {
        // In a real app, you would show a push notification
        // For now, we'll just show a toast
        if (rideRequestsList.isNotEmpty()) {
            val latestRequest = rideRequestsList.first()
            Toast.makeText(this, "New ride request from ${latestRequest.passengerName}!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupRecyclerView() {
        rideRequestAdapter = RideRequestAdapter(rideRequestsList) { rideRequest ->
            // Show ride details dialog
            showRideDetailsDialog(rideRequest)
        }
        
        binding.recyclerViewRideRequests.apply {
            layoutManager = LinearLayoutManager(this@DriverRideRequestsActivity)
            adapter = rideRequestAdapter
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnRefresh.setOnClickListener {
            loadRideRequests()
        }
    }

    private fun loadRideRequests() {
        binding.progressBar.visibility = android.view.View.VISIBLE
        
        // Simplified query without orderBy to avoid index requirements
        firestore.collection("rideRequests")
            .whereEqualTo("status", "pending")
            .get()
            .addOnSuccessListener { documents ->
                binding.progressBar.visibility = android.view.View.GONE
                rideRequestsList.clear()
                
                for (document in documents) {
                    try {
                        val rideRequest = document.toObject(RideRequest::class.java)
                        rideRequest.rideId = document.id
                        rideRequestsList.add(rideRequest)
                    } catch (e: Exception) {
                        println("Error parsing ride request: ${e.message}")
                    }
                }
                
                // Sort by distance (shortest first) then by timestamp
                rideRequestsList.sortWith(compareBy<RideRequest> { it.distance }.thenByDescending { it.requestedAt })
                
                rideRequestAdapter.notifyDataSetChanged()
                
                if (rideRequestsList.isEmpty()) {
                    binding.tvNoRequests.visibility = android.view.View.VISIBLE
                } else {
                    binding.tvNoRequests.visibility = android.view.View.GONE
                }
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = android.view.View.GONE
                println("Firestore error: ${e.message}")
                Toast.makeText(this, "Error loading ride requests: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun showRideDetailsDialog(rideRequest: RideRequest) {
        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Ride Request Details")
            .setMessage("""
                Passenger: ${rideRequest.passengerName}
                Phone: ${rideRequest.passengerPhone}
                From: ${rideRequest.pickupLocation}
                To: ${rideRequest.destination}
                Fare: K ${rideRequest.fare}
                Distance: ${rideRequest.distance} km
                Time: ${rideRequest.estimatedTime} min
            """.trimIndent())
            .setPositiveButton("Accept") { _, _ ->
                acceptRideRequest(rideRequest)
            }
            .setNegativeButton("Decline") { _, _ ->
                declineRideRequest(rideRequest)
            }
            .setNeutralButton("Cancel", null)
            .create()
        
        dialog.show()
    }

    private fun acceptRideRequest(rideRequest: RideRequest) {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show()
            return
        }

        // Get driver details
        firestore.collection("driverProfiles").document(currentUser.uid)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val driver = document.toObject(DriverProfile::class.java)
                    if (driver != null) {
                        // Use real-time ride tracker to accept ride
                        rideTracker.assignDriver(
                            rideRequest.rideId,
                            currentUser.uid,
                            driver.name,
                            driver.phone,
                            "${driver.vehicleModel} - ${driver.vehicleNumber}"
                        )
                        
                        // Update driver availability
                        firestore.collection("driverProfiles").document(currentUser.uid)
                            .update("isAvailable", false)
                            .addOnSuccessListener {
                                Toast.makeText(this, "Ride accepted successfully!", Toast.LENGTH_SHORT).show()
                                
                                // Start real-time ride tracking
                                val intent = Intent(this, RealtimeRideTrackingActivity::class.java)
                                intent.putExtra("rideId", rideRequest.rideId)
                                intent.putExtra("isDriver", true)
                                startActivity(intent)
                            }
                    }
                }
            }
    }

    private fun declineRideRequest(rideRequest: RideRequest) {
        // For now, just remove from the list
        // In a real app, you might want to track declined requests
        Toast.makeText(this, "Ride request declined", Toast.LENGTH_SHORT).show()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        rideRequestsListener?.remove()
    }
}
