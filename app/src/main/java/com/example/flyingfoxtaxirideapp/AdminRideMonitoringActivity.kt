package com.example.flyingfoxtaxirideapp

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.flyingfoxtaxirideapp.databinding.ActivityAdminRideMonitoringBinding
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class AdminRideMonitoringActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAdminRideMonitoringBinding
    private lateinit var firestore: FirebaseFirestore
    private lateinit var rideAdapter: RideAdapter
    private val ridesList = mutableListOf<Ride>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminRideMonitoringBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firestore = FirebaseFirestore.getInstance()
        setupRecyclerView()
        setupClickListeners()
        loadRides()
    }

    private fun setupRecyclerView() {
        rideAdapter = RideAdapter(ridesList) { ride, action ->
            when (action) {
                "view_details" -> viewRideDetails(ride)
                "update_status" -> updateRideStatus(ride)
                "contact_driver" -> contactDriver(ride)
                "contact_passenger" -> contactPassenger(ride)
            }
        }
        
        binding.recyclerViewRides.apply {
            layoutManager = LinearLayoutManager(this@AdminRideMonitoringActivity)
            adapter = rideAdapter
        }
    }

    private fun setupClickListeners() {
        binding.btnRefresh.setOnClickListener {
            loadRides()
        }

        binding.btnFilterAll.setOnClickListener {
            loadRides()
        }

        binding.btnFilterPending.setOnClickListener {
            loadRidesByStatus("pending")
        }

        binding.btnFilterInProgress.setOnClickListener {
            loadRidesByStatus("in_progress")
        }

        binding.btnFilterCompleted.setOnClickListener {
            loadRidesByStatus("completed")
        }

        binding.btnFilterCancelled.setOnClickListener {
            loadRidesByStatus("cancelled")
        }

        binding.btnBack.setOnClickListener {
            finish()
        }
    }

    private fun loadRides() {
        binding.progressBar.visibility = android.view.View.VISIBLE
        
        firestore.collection("rides")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                binding.progressBar.visibility = android.view.View.GONE
                
                if (error != null) {
                    Toast.makeText(this, "Error loading rides: ${error.message}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                ridesList.clear()
                snapshot?.documents?.forEach { document ->
                    val ride = document.toObject(Ride::class.java)
                    ride?.let { ridesList.add(it) }
                }
                
                rideAdapter.notifyDataSetChanged()
                updateStatistics()
            }
    }

    private fun loadRidesByStatus(status: String) {
        binding.progressBar.visibility = android.view.View.VISIBLE
        
        firestore.collection("rides")
            .whereEqualTo("status", status)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                binding.progressBar.visibility = android.view.View.GONE
                
                if (error != null) {
                    Toast.makeText(this, "Error loading rides: ${error.message}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                ridesList.clear()
                snapshot?.documents?.forEach { document ->
                    val ride = document.toObject(Ride::class.java)
                    ride?.let { ridesList.add(it) }
                }
                
                rideAdapter.notifyDataSetChanged()
                updateStatistics()
            }
    }

    private fun updateStatistics() {
        val totalRides = ridesList.size
        val pendingRides = ridesList.count { it.status == "pending" }
        val inProgressRides = ridesList.count { it.status == "in_progress" }
        val completedRides = ridesList.count { it.status == "completed" }
        val totalRevenue = ridesList.filter { it.status == "completed" }.sumOf { it.fare }

        binding.tvTotalRides.text = totalRides.toString()
        binding.tvPendingRides.text = pendingRides.toString()
        binding.tvInProgressRides.text = inProgressRides.toString()
        binding.tvCompletedRides.text = completedRides.toString()
            binding.tvTotalRevenue.text = String.format("K %.2f", totalRevenue)
    }

    private fun viewRideDetails(ride: Ride) {
        // Show ride details in a dialog or new activity
        val details = """
            Ride ID: ${ride.rideId}
            Passenger: ${ride.passengerName}
            Driver: ${ride.driverName}
            From: ${ride.pickupLocation}
            To: ${ride.destination}
            Fare: $${String.format("%.2f", ride.fare)}
            Status: ${ride.status}
            Distance: ${String.format("%.1f", ride.distance)} km
            Time: ${ride.actualTime} min
        """.trimIndent()
        
        Toast.makeText(this, details, Toast.LENGTH_LONG).show()
    }

    private fun updateRideStatus(ride: Ride) {
        // Show status update dialog
        val statusOptions = arrayOf("pending", "accepted", "in_progress", "completed", "cancelled")
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Update Ride Status")
            .setItems(statusOptions) { _, which ->
                val newStatus = statusOptions[which]
                updateRideStatusInFirestore(ride.rideId, newStatus)
            }
            .show()
    }

    private fun updateRideStatusInFirestore(rideId: String, newStatus: String) {
        firestore.collection("rides").document(rideId)
            .update("status", newStatus)
            .addOnSuccessListener {
                Toast.makeText(this, "Ride status updated to $newStatus", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to update status: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun contactDriver(ride: Ride) {
        Toast.makeText(this, "Contacting driver: ${ride.driverName}", Toast.LENGTH_SHORT).show()
        // In a real app, this would open phone dialer or messaging app
    }

    private fun contactPassenger(ride: Ride) {
        Toast.makeText(this, "Contacting passenger: ${ride.passengerName}", Toast.LENGTH_SHORT).show()
        // In a real app, this would open phone dialer or messaging app
    }
}
