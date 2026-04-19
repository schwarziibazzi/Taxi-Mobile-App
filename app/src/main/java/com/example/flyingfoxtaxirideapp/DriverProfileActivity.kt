package com.example.flyingfoxtaxirideapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.flyingfoxtaxirideapp.databinding.ActivityDriverProfileBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.DocumentSnapshot

class DriverProfileActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDriverProfileBinding
    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private var driverId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDriverProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firestore = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()
        driverId = intent.getStringExtra("driver_id")
        
        if (driverId != null) {
            loadDriverProfile(driverId!!)
        } else {
            Toast.makeText(this, "Driver ID not provided", Toast.LENGTH_SHORT).show()
            finish()
        }

        setupClickListeners()
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnBookRide.setOnClickListener {
            // TODO: Implement ride booking with this driver
            Toast.makeText(this, "Book ride with this driver feature coming soon!", Toast.LENGTH_SHORT).show()
        }

        binding.btnCallDriver.setOnClickListener {
            // TODO: Implement calling driver functionality
            Toast.makeText(this, "Call driver feature coming soon!", Toast.LENGTH_SHORT).show()
        }

        binding.btnChangePassword.setOnClickListener {
            val intent = Intent(this, DriverChangePasswordActivity::class.java)
            startActivity(intent)
        }
    }

    private fun loadDriverProfile(driverId: String) {
        firestore.collection("driverProfiles").document(driverId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    displayDriverProfile(document)
                } else {
                    Toast.makeText(this, "Driver profile not found", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error loading driver profile", Toast.LENGTH_SHORT).show()
                finish()
            }
    }

    private fun displayDriverProfile(document: DocumentSnapshot) {
        val profile = document.toObject(DriverProfile::class.java)
        profile?.let {
            binding.tvDriverName.text = it.name
            binding.tvDriverEmail.text = it.email
            binding.tvPhoneNumber.text = it.phone
            binding.tvLicenseNumber.text = it.licenseNumber
            binding.tvVehicleModel.text = it.vehicleModel
            binding.tvVehicleNumber.text = it.vehicleNumber
            binding.tvRating.text = String.format("%.1f", it.rating)
            binding.tvTotalRides.text = it.totalRides.toString()
            binding.tvExperience.text = "${it.yearsOfExperience} years"
            binding.tvCurrentLocation.text = it.currentLocation
            
            // Set availability status
            if (it.isAvailable) {
                binding.tvAvailability.text = "Available"
                binding.tvAvailability.setTextColor(getColor(android.R.color.holo_green_dark))
                binding.btnBookRide.isEnabled = true
            } else {
                binding.tvAvailability.text = "Busy"
                binding.tvAvailability.setTextColor(getColor(android.R.color.holo_red_dark))
                binding.btnBookRide.isEnabled = false
                binding.btnBookRide.text = "Not Available"
            }

            // Display languages
            if (it.languages.isNotEmpty()) {
                binding.tvLanguages.text = it.languages.joinToString(", ")
            } else {
                binding.tvLanguages.text = "Not specified"
            }

            // Display specialties
            if (it.specialties.isNotEmpty()) {
                binding.tvSpecialties.text = it.specialties.joinToString(", ")
            } else {
                binding.tvSpecialties.text = "Not specified"
            }

            // Set rating stars (simplified)
            val rating = it.rating
            val starsText = when {
                rating >= 4.5 -> "⭐⭐⭐⭐⭐"
                rating >= 3.5 -> "⭐⭐⭐⭐☆"
                rating >= 2.5 -> "⭐⭐⭐☆☆"
                rating >= 1.5 -> "⭐⭐☆☆☆"
                rating > 0 -> "⭐☆☆☆☆"
                else -> "No ratings yet"
            }
            binding.tvStarRating.text = starsText

            // Load profile image
            if (it.profileImageUrl.isNotEmpty()) {
                Glide.with(this)
                    .load(it.profileImageUrl)
                    .into(binding.ivDriverImage)
            }
        }
    }
}
