package com.example.flyingfoxtaxirideapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.flyingfoxtaxirideapp.databinding.ActivityAdminDriverManagementBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class AdminDriverManagementActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAdminDriverManagementBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var driverAdapter: AdminDriverAdapter
    private val driversList = mutableListOf<DriverProfile>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminDriverManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        setupRecyclerView()
        loadDrivers()
        setupClickListeners()
    }

    private fun setupRecyclerView() {
        driverAdapter = AdminDriverAdapter(driversList) { driver, action ->
            when (action) {
                "view" -> viewDriverDetails(driver)
                "toggle" -> toggleDriverStatus(driver)
                "edit" -> editDriverProfile(driver)
                "delete" -> deleteDriver(driver)
            }
        }
        
        binding.recyclerViewDrivers.apply {
            layoutManager = LinearLayoutManager(this@AdminDriverManagementActivity)
            adapter = driverAdapter
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnAddDriver.setOnClickListener {
            val intent = Intent(this, AdminAddDriverActivity::class.java)
            startActivity(intent)
        }

        binding.btnRefresh.setOnClickListener {
            loadDrivers()
        }
    }

    private fun loadDrivers() {
        binding.progressBar.visibility = android.view.View.VISIBLE
        
        firestore.collection("driverProfiles")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->
                driversList.clear()
                for (document in documents) {
                    val driver = document.toObject(DriverProfile::class.java)
                    driver.driverId = document.id
                    driversList.add(driver)
                }
                driverAdapter.notifyDataSetChanged()
                binding.progressBar.visibility = android.view.View.GONE
                
                if (driversList.isEmpty()) {
                    binding.tvNoDrivers.visibility = android.view.View.VISIBLE
                } else {
                    binding.tvNoDrivers.visibility = android.view.View.GONE
                }
            }
            .addOnFailureListener {
                binding.progressBar.visibility = android.view.View.GONE
                Toast.makeText(this, "Error loading drivers: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun viewDriverDetails(driver: DriverProfile) {
        val intent = Intent(this, DriverProfileActivity::class.java)
        intent.putExtra("driverId", driver.driverId)
        startActivity(intent)
    }

    private fun toggleDriverStatus(driver: DriverProfile) {
        val newStatus = !driver.isAvailable
        firestore.collection("driverProfiles").document(driver.driverId)
            .update("isAvailable", newStatus)
            .addOnSuccessListener {
                driver.isAvailable = newStatus
                driverAdapter.notifyDataSetChanged()
                Toast.makeText(this, "Driver status updated", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to update driver status: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun editDriverProfile(driver: DriverProfile) {
        val intent = Intent(this, AdminEditDriverActivity::class.java)
        intent.putExtra("driverId", driver.driverId)
        startActivity(intent)
    }

    private fun deleteDriver(driver: DriverProfile) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Delete Driver")
            .setMessage("Are you sure you want to delete ${driver.name}? This action cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                firestore.collection("driverProfiles").document(driver.driverId)
                    .delete()
                    .addOnSuccessListener {
                        driversList.remove(driver)
                        driverAdapter.notifyDataSetChanged()
                        Toast.makeText(this, "Driver deleted successfully", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Failed to delete driver: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
