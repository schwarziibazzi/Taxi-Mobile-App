package com.example.flyingfoxtaxirideapp

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.example.flyingfoxtaxirideapp.databinding.ActivityAdminEditDriverBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage

class AdminEditDriverActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAdminEditDriverBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var storage: FirebaseStorage
    private var driverId: String? = null
    private var selectedImageUri: Uri? = null
    private var currentProfileImageUrl: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminEditDriverBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()
        driverId = intent.getStringExtra("driverId")
        
        if (driverId != null) {
            loadDriverProfile()
        } else {
            Toast.makeText(this, "Driver ID not found", Toast.LENGTH_SHORT).show()
            finish()
        }
        
        setupClickListeners()
    }

    private fun setupClickListeners() {
        binding.btnSave.setOnClickListener {
            saveDriverProfile()
        }

        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnSelectImage.setOnClickListener {
            checkPermissionsAndSelectImage()
        }
    }

    private fun loadDriverProfile() {
        firestore.collection("driverProfiles").document(driverId!!)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val profile = document.toObject(DriverProfile::class.java)
                    if (profile != null) {
                        populateFields(profile)
                    }
                } else {
                    Toast.makeText(this, "Driver profile not found", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error loading driver profile: ${it.message}", Toast.LENGTH_SHORT).show()
                finish()
            }
    }

    private fun populateFields(profile: DriverProfile) {
        binding.etName.setText(profile.name)
        binding.etEmail.setText(profile.email)
        binding.etPhone.setText(profile.phone)
        binding.etLicenseNumber.setText(profile.licenseNumber)
        binding.etVehicleModel.setText(profile.vehicleModel)
        binding.etVehicleNumber.setText(profile.vehicleNumber)
        binding.etExperience.setText(profile.yearsOfExperience.toString())
        binding.etCurrentLocation.setText(profile.currentLocation)
        binding.etLanguages.setText(profile.languages.joinToString(", "))
        binding.etSpecialties.setText(profile.specialties.joinToString(", "))
        
        // Load profile image
        currentProfileImageUrl = profile.profileImageUrl
        if (profile.profileImageUrl.isNotEmpty()) {
            Glide.with(this)
                .load(profile.profileImageUrl)
                .into(binding.ivProfileImage)
        }
    }

    private fun saveDriverProfile() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        val licenseNumber = binding.etLicenseNumber.text.toString().trim()
        val vehicleModel = binding.etVehicleModel.text.toString().trim()
        val vehicleNumber = binding.etVehicleNumber.text.toString().trim()
        val experience = binding.etExperience.text.toString().trim()
        val currentLocation = binding.etCurrentLocation.text.toString().trim()
        val languages = binding.etLanguages.text.toString().trim()
        val specialties = binding.etSpecialties.text.toString().trim()

        if (name.isEmpty() || email.isEmpty() || phone.isEmpty() || licenseNumber.isEmpty() ||
            vehicleModel.isEmpty() || vehicleNumber.isEmpty()) {
            Toast.makeText(this, "Please fill in all required fields", Toast.LENGTH_SHORT).show()
            return
        }

        val profile = DriverProfile(
            driverId = driverId!!,
            name = name,
            email = email,
            phone = phone,
            licenseNumber = licenseNumber,
            vehicleModel = vehicleModel,
            vehicleNumber = vehicleNumber,
            yearsOfExperience = experience.toIntOrNull() ?: 0,
            currentLocation = currentLocation,
            languages = if (languages.isNotEmpty()) languages.split(",").map { it.trim() } else emptyList(),
            specialties = if (specialties.isNotEmpty()) specialties.split(",").map { it.trim() } else emptyList(),
            profileImageUrl = currentProfileImageUrl,
            updatedAt = System.currentTimeMillis()
        )

        uploadImageAndSaveProfile(profile)
    }

    private fun checkPermissionsAndSelectImage() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(
                Manifest.permission.CAMERA,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ), 100)
        } else {
            selectImage()
        }
    }

    private fun selectImage() {
        val intent = Intent(Intent.ACTION_PICK)
        intent.type = "image/*"
        imagePickerLauncher.launch(intent)
    }

    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                selectedImageUri = uri
                binding.ivProfileImage.setImageURI(uri)
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            selectImage()
        } else {
            Toast.makeText(this, "Camera permission is required to select profile image", Toast.LENGTH_SHORT).show()
        }
    }

    private fun uploadImageAndSaveProfile(profile: DriverProfile) {
        if (selectedImageUri != null) {
            // Create a simpler path structure
            val fileName = "driver_${driverId}_${System.currentTimeMillis()}.jpg"
            val imageRef = storage.reference.child("images/$fileName")
            
            // Add debug logging
            println("Uploading image to: images/$fileName")
            println("Image URI: $selectedImageUri")
            
            imageRef.putFile(selectedImageUri!!)
                .addOnSuccessListener { taskSnapshot ->
                    println("Image upload successful")
                    imageRef.downloadUrl.addOnSuccessListener { uri ->
                        println("Download URL: $uri")
                        val updatedProfile = profile.copy(profileImageUrl = uri.toString())
                        saveProfileToFirestore(updatedProfile)
                    }
                    .addOnFailureListener { e ->
                        println("Failed to get download URL: ${e.message}")
                        Toast.makeText(this, "Failed to get image URL: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
                .addOnFailureListener { e ->
                    println("Image upload failed: ${e.message}")
                    Toast.makeText(this, "Failed to upload image: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        } else {
            saveProfileToFirestore(profile)
        }
    }

    private fun saveProfileToFirestore(profile: DriverProfile) {
        firestore.collection("driverProfiles").document(driverId!!)
            .set(profile)
            .addOnSuccessListener {
                Toast.makeText(this, "Driver profile updated successfully!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error updating driver profile: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
