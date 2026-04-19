package com.example.flyingfoxtaxirideapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.flyingfoxtaxirideapp.databinding.ActivityPassengerSelectDriverBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class PassengerSelectDriverActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPassengerSelectDriverBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var driverAdapter: DriverSelectionAdapter
    private val availableDriversList = mutableListOf<DriverProfile>()
    private var pickupLocation: String = ""
    private var destination: String = ""
    private var calculatedFare: Double = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPassengerSelectDriverBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        // Get ride details from intent
        pickupLocation = intent.getStringExtra("pickupLocation") ?: ""
        destination = intent.getStringExtra("destination") ?: ""
        calculatedFare = intent.getDoubleExtra("fare", 0.0)

        setupRecyclerView()
        setupClickListeners()
        loadAvailableDrivers()
    }

    private fun setupRecyclerView() {
        driverAdapter = DriverSelectionAdapter(availableDriversList) { driver ->
            selectDriver(driver)
        }
        binding.recyclerViewDrivers.apply {
            layoutManager = LinearLayoutManager(this@PassengerSelectDriverActivity)
            adapter = driverAdapter
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnRefresh.setOnClickListener {
            loadAvailableDrivers()
        }

        binding.btnBookAnyDriver.setOnClickListener {
            bookWithAnyAvailableDriver()
        }
    }

    private fun loadAvailableDrivers() {
        binding.progressBar.visibility = View.VISIBLE
        binding.tvNoDrivers.visibility = View.GONE

        // Load only online drivers
        firestore.collection("drivers")
            .whereEqualTo("isOnline", true)
            .get()
            .addOnSuccessListener { documents ->
                availableDriversList.clear()
                
                for (document in documents) {
                    try {
                        val driver = document.toObject(DriverProfile::class.java)
                        driver.driverId = document.id
                        availableDriversList.add(driver)
                    } catch (e: Exception) {
                        println("Error parsing driver: ${e.message}")
                    }
                }

                // Sort by rating (highest first)
                availableDriversList.sortByDescending { it.rating }

                driverAdapter.notifyDataSetChanged()
                binding.progressBar.visibility = View.GONE

                if (availableDriversList.isEmpty()) {
                    binding.tvNoDrivers.visibility = View.VISIBLE
                    binding.tvNoDrivers.text = "No drivers available at the moment. Please try again later."
                } else {
                    binding.tvAvailableDrivers.text = "Available Drivers (${availableDriversList.size})"
                }
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Error loading drivers: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun selectDriver(driver: DriverProfile) {
        // Check if driver is still available
        firestore.collection("drivers").document(driver.driverId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val isOnline = document.getBoolean("isOnline") ?: false
                    if (isOnline) {
                        // Driver is available, proceed with booking
                        proceedWithBooking(driver)
                    } else {
                        // Driver is no longer available
                        showDriverUnavailableMessage(driver)
                    }
                } else {
                    Toast.makeText(this, "Driver profile not found", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error checking driver availability", Toast.LENGTH_SHORT).show()
            }
    }

    private fun proceedWithBooking(driver: DriverProfile) {
        val intent = Intent(this, RideBookingActivity::class.java)
        intent.putExtra("selectedDriverId", driver.driverId)
        intent.putExtra("selectedDriverName", driver.name)
        intent.putExtra("selectedDriverPhone", driver.phone)
        intent.putExtra("selectedDriverVehicle", "${driver.vehicleModel} - ${driver.vehicleNumber}")
        intent.putExtra("pickupLocation", pickupLocation)
        intent.putExtra("destination", destination)
        intent.putExtra("fare", calculatedFare)
        startActivity(intent)
        finish()
    }

    private fun showDriverUnavailableMessage(driver: DriverProfile) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("🚗 Driver Unavailable")
            .setMessage("${driver.name} is currently not available. They may be:\n\n• On another ride\n• Taking a break\n• Offline\n• In a different area\n\nWe'll notify you when they become available, or you can select another driver now.")
            .setPositiveButton("🔄 Select Another Driver") { _, _ ->
                // Refresh the driver list
                loadAvailableDrivers()
            }
            .setNeutralButton("📱 Notify When Available") { _, _ ->
                // Add to notification list (simplified implementation)
                addToNotificationList(driver)
            }
            .setNegativeButton("❌ Cancel", null)
            .show()
    }

    private fun addToNotificationList(driver: DriverProfile) {
        // In a real app, this would save to Firestore and send push notifications
        Toast.makeText(this, "We'll notify you when ${driver.name} becomes available!", Toast.LENGTH_LONG).show()
        
        // For demo purposes, just show a message
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("📱 Notification Set")
            .setMessage("We'll send you a notification when ${driver.name} becomes available for rides.")
            .setPositiveButton("OK") { _, _ ->
                loadAvailableDrivers()
            }
            .show()
    }

    private fun bookWithAnyAvailableDriver() {
        if (availableDriversList.isNotEmpty()) {
            // Select the first available driver (highest rated)
            val selectedDriver = availableDriversList.first()
            proceedWithBooking(selectedDriver)
        } else {
            Toast.makeText(this, "No drivers available. Please try again later.", Toast.LENGTH_SHORT).show()
        }
    }
}
