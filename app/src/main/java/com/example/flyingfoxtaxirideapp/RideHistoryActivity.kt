package com.example.flyingfoxtaxirideapp

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.flyingfoxtaxirideapp.databinding.ActivityRideHistoryBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class RideHistoryActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRideHistoryBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var rideHistoryAdapter: RideHistoryAdapter
    private val rideHistoryList = mutableListOf<RideRequest>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRideHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        setupRecyclerView()
        loadRideHistory()
        setupClickListeners()
    }

    private fun setupRecyclerView() {
        rideHistoryAdapter = RideHistoryAdapter(
            rides = rideHistoryList,
            onItemClick = { rideRequest ->
                // Show ride details
                showRideDetails(rideRequest)
            }
        )
        
        binding.recyclerViewRideHistory.apply {
            layoutManager = LinearLayoutManager(this@RideHistoryActivity)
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
            .whereIn("status", listOf("completed", "cancelled"))
            .orderBy("requestedAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->
                rideHistoryList.clear()
                for (document in documents) {
                    val rideRequest = document.toObject(RideRequest::class.java)
                    rideRequest.rideId = document.id
                    rideHistoryList.add(rideRequest)
                }
                rideHistoryAdapter.notifyDataSetChanged()
                binding.progressBar.visibility = android.view.View.GONE
                
                if (rideHistoryList.isEmpty()) {
                    binding.tvNoHistory.visibility = android.view.View.VISIBLE
                } else {
                    binding.tvNoHistory.visibility = android.view.View.GONE
                }
            }
            .addOnFailureListener {
                binding.progressBar.visibility = android.view.View.GONE
                Toast.makeText(this, "Error loading ride history: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showRideDetails(rideRequest: RideRequest) {
        val statusText = when (rideRequest.status) {
            "completed" -> "Completed"
            "cancelled" -> "Cancelled"
            else -> "Unknown"
        }

        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Ride Details")
            .setMessage("""
                Status: $statusText
                From: ${rideRequest.pickupLocation}
                To: ${rideRequest.destination}
                Fare: $${rideRequest.fare}
                Distance: ${rideRequest.distance} km
                Driver: ${rideRequest.driverName}
                Vehicle: ${rideRequest.vehicleModel} (${rideRequest.vehicleNumber})
            """.trimIndent())
            .setPositiveButton("OK", null)
            .create()
        
        dialog.show()
    }
}
