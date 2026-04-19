package com.example.flyingfoxtaxirideapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.flyingfoxtaxirideapp.databinding.ActivityPassengerViewDriversBinding
import com.google.firebase.firestore.FirebaseFirestore
import com.bumptech.glide.Glide

class PassengerViewDriversActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPassengerViewDriversBinding
    private lateinit var firestore: FirebaseFirestore
    private lateinit var driverAdapter: DriverAdapter
    private val driversList = mutableListOf<DriverProfile>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPassengerViewDriversBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firestore = FirebaseFirestore.getInstance()
        setupRecyclerView()
        setupClickListeners()
        loadDrivers()
    }

    private fun setupRecyclerView() {
        driverAdapter = DriverAdapter(driversList) { driver ->
            viewDriverProfile(driver)
        }
        
        binding.recyclerViewDrivers.apply {
            layoutManager = LinearLayoutManager(this@PassengerViewDriversActivity)
            adapter = driverAdapter
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnRefresh.setOnClickListener {
            loadDrivers()
        }

        binding.btnFilterAvailable.setOnClickListener {
            loadAvailableDrivers()
        }

        binding.btnFilterAll.setOnClickListener {
            loadDrivers()
        }
    }

    private fun loadDrivers() {
        binding.progressBar.visibility = android.view.View.VISIBLE
        
        firestore.collection("driverProfiles")
            .get()
            .addOnSuccessListener { documents ->
                binding.progressBar.visibility = android.view.View.GONE
                driversList.clear()
                
                for (document in documents) {
                    try {
                        val driver = document.toObject(DriverProfile::class.java)
                        driversList.add(driver)
                    } catch (e: Exception) {
                        println("Error parsing driver: ${e.message}")
                    }
                }
                
                driverAdapter.notifyDataSetChanged()
                updateStatistics()
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = android.view.View.GONE
                Toast.makeText(this, "Error loading drivers: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadAvailableDrivers() {
        binding.progressBar.visibility = android.view.View.VISIBLE
        
        firestore.collection("drivers")
            .whereEqualTo("isOnline", true)
            .get()
            .addOnSuccessListener { documents ->
                binding.progressBar.visibility = android.view.View.GONE
                driversList.clear()
                
                for (document in documents) {
                    val driverId = document.id
                    // Get driver profile details
                    firestore.collection("driverProfiles").document(driverId)
                        .get()
                        .addOnSuccessListener { profileDoc ->
                            if (profileDoc.exists()) {
                                val driver = profileDoc.toObject(DriverProfile::class.java)
                                driver?.let { driversList.add(it) }
                                driverAdapter.notifyDataSetChanged()
                                updateStatistics()
                            }
                        }
                }
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = android.view.View.GONE
                Toast.makeText(this, "Error loading available drivers: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateStatistics() {
        val totalDrivers = driversList.size
        val availableDrivers = driversList.count { it.isAvailable }
        
        binding.tvTotalDrivers.text = totalDrivers.toString()
        binding.tvAvailableDrivers.text = availableDrivers.toString()
    }

    private fun viewDriverProfile(driver: DriverProfile) {
        val intent = Intent(this, DriverProfileActivity::class.java)
        intent.putExtra("driverId", driver.driverId)
        intent.putExtra("driverName", driver.name)
        intent.putExtra("driverPhone", driver.phone)
        intent.putExtra("driverEmail", driver.email)
        intent.putExtra("driverLicense", driver.licenseNumber)
        intent.putExtra("driverVehicle", driver.vehicleModel)
        intent.putExtra("driverVehicleNumber", driver.vehicleNumber)
        intent.putExtra("driverExperience", driver.yearsOfExperience.toString())
        intent.putExtra("driverLocation", driver.currentLocation)
        intent.putExtra("driverLanguages", driver.languages.joinToString(", "))
        intent.putExtra("driverSpecialties", driver.specialties.joinToString(", "))
        intent.putExtra("driverImageUrl", driver.profileImageUrl)
        startActivity(intent)
    }
}
