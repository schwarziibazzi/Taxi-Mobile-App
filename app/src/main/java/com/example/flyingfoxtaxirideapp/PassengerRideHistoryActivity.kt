package com.example.flyingfoxtaxirideapp

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.flyingfoxtaxirideapp.databinding.ActivityPassengerRideHistoryBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class PassengerRideHistoryActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPassengerRideHistoryBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var rideHistoryAdapter: RideHistoryAdapter
    private val rideHistoryList = mutableListOf<RideRequest>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPassengerRideHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        setupRecyclerView()
        setupClickListeners()
        loadRideHistory()
    }

    private fun setupRecyclerView() {
        rideHistoryAdapter = RideHistoryAdapter(rideHistoryList) { ride ->
            viewRideDetails(ride)
        }
        
        binding.recyclerViewRideHistory.apply {
            layoutManager = LinearLayoutManager(this@PassengerRideHistoryActivity)
            adapter = rideHistoryAdapter
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnRefresh.setOnClickListener {
            loadRideHistory()
        }

        binding.btnFilterAll.setOnClickListener {
            loadRideHistory()
        }

        binding.btnFilterCompleted.setOnClickListener {
            loadRideHistoryByStatus("completed")
        }

        binding.btnFilterCancelled.setOnClickListener {
            loadRideHistoryByStatus("cancelled")
        }
    }

    private fun loadRideHistory() {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show()
            return
        }

        binding.progressBar.visibility = android.view.View.VISIBLE
        
        firestore.collection("rideRequests")
            .whereEqualTo("passengerId", currentUser.uid)
            .get()
            .addOnSuccessListener { documents ->
                binding.progressBar.visibility = android.view.View.GONE
                rideHistoryList.clear()
                
                for (document in documents) {
                    try {
                        val rideRequest = document.toObject(RideRequest::class.java)
                        rideRequest.rideId = document.id
                        rideHistoryList.add(rideRequest)
                    } catch (e: Exception) {
                        println("Error parsing ride request: ${e.message}")
                    }
                }
                
                // Sort by request time (newest first)
                rideHistoryList.sortByDescending { it.requestedAt }
                
                rideHistoryAdapter.notifyDataSetChanged()
                updateStatistics()
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = android.view.View.GONE
                Toast.makeText(this, "Error loading ride history: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadRideHistoryByStatus(status: String) {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show()
            return
        }

        binding.progressBar.visibility = android.view.View.VISIBLE
        
        firestore.collection("rideRequests")
            .whereEqualTo("passengerId", currentUser.uid)
            .whereEqualTo("status", status)
            .get()
            .addOnSuccessListener { documents ->
                binding.progressBar.visibility = android.view.View.GONE
                rideHistoryList.clear()
                
                for (document in documents) {
                    try {
                        val rideRequest = document.toObject(RideRequest::class.java)
                        rideRequest.rideId = document.id
                        rideHistoryList.add(rideRequest)
                    } catch (e: Exception) {
                        println("Error parsing ride request: ${e.message}")
                    }
                }
                
                // Sort by request time (newest first)
                rideHistoryList.sortByDescending { it.requestedAt }
                
                rideHistoryAdapter.notifyDataSetChanged()
                updateStatistics()
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = android.view.View.GONE
                Toast.makeText(this, "Error loading ride history: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateStatistics() {
        val totalRides = rideHistoryList.size
        val completedRides = rideHistoryList.count { it.status == "completed" }
        val cancelledRides = rideHistoryList.count { it.status == "cancelled" }
        val totalSpent = rideHistoryList.filter { it.status == "completed" }.sumOf { it.fare }

        binding.tvTotalRides.text = totalRides.toString()
        binding.tvCompletedRides.text = completedRides.toString()
        binding.tvCancelledRides.text = cancelledRides.toString()
        binding.tvTotalSpent.text = String.format("$%.2f", totalSpent)
    }

    private fun viewRideDetails(ride: RideRequest) {
        val details = """
            Ride ID: ${ride.rideId}
            Driver: ${ride.driverName}
            From: ${ride.pickupLocation}
            To: ${ride.destination}
                Fare: K ${String.format("%.2f", ride.fare)}
            Status: ${ride.status}
            Distance: ${String.format("%.1f", ride.distance)} km
            Time: ${ride.estimatedTime} min
        """.trimIndent()
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Ride Details")
            .setMessage(details)
            .setPositiveButton("OK", null)
            .show()
    }
}
