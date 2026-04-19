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
import com.example.flyingfoxtaxirideapp.databinding.ActivityDriverProfileEditBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import java.util.*

class DriverProfileEditActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDriverProfileEditBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var storage: FirebaseStorage
    private var driverId: String? = null
    private var selectedImageUri: Uri? = null
    private var currentProfileImageUrl: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDriverProfileEditBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()
        driverId = auth.currentUser?.uid

        if (driverId != null) {
            loadDriverProfile()
        } else {
            Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show()
            finish()
        }

        setupClickListeners()
    }

    private fun setupClickListeners() {
        binding.btnSave.setOnClickListener {
            saveDriverProfile()
        }

        binding.btnCancel.setOnClickListener {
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
                    profile?.let {
                        populateFields(it)
                    }
                } else {
                    // Create new profile with current user info
                    val currentUser = auth.currentUser
                    binding.etName.setText(currentUser?.displayName ?: "")
                    binding.etEmail.setText(currentUser?.email ?: "")
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error loading profile", Toast.LENGTH_SHORT).show()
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
            // Create a more specific path structure
            val fileName = "driver_${driverId}_${System.currentTimeMillis()}.jpg"
            val imageRef = storage.reference.child("driver_profiles/$fileName")
            
            // Add debug logging
            println("Uploading image to: driver_profiles/$fileName")
            println("Image URI: $selectedImageUri")
            println("Storage reference: ${storage.reference}")
            println("User authenticated: ${auth.currentUser != null}")
            
            // Show progress
            Toast.makeText(this, "Uploading image...", Toast.LENGTH_SHORT).show()
            
            // Create metadata for the upload
            val metadata = com.google.firebase.storage.StorageMetadata.Builder()
                .setContentType("image/jpeg")
                .build()
            
            imageRef.putFile(selectedImageUri!!, metadata)
                .addOnSuccessListener { taskSnapshot ->
                    println("Image upload successful")
                    println("Task snapshot: $taskSnapshot")
                    
                    // Get download URL
                    imageRef.downloadUrl.addOnSuccessListener { uri ->
                        println("Download URL: $uri")
                        val updatedProfile = profile.copy(profileImageUrl = uri.toString())
                        saveProfileToFirestore(updatedProfile)
                    }
                    .addOnFailureListener { e ->
                        println("Failed to get download URL: ${e.message}")
                        println("Exception: ${e.javaClass.simpleName}")
                        Toast.makeText(this, "Failed to get image URL: ${e.message}", Toast.LENGTH_LONG).show()
                        // Save profile without image
                        saveProfileToFirestore(profile)
                    }
                }
                .addOnFailureListener { e ->
                    println("Image upload failed: ${e.message}")
                    println("Exception type: ${e.javaClass.simpleName}")
                    println("Exception details: $e")
                    
                    // Try alternative upload method
                    tryAlternativeUpload(profile)
                }
        } else {
            saveProfileToFirestore(profile)
        }
    }
    
    private fun tryAlternativeUpload(profile: DriverProfile) {
        // Try with a different path structure
        val fileName = "profile_${driverId}_${System.currentTimeMillis()}.jpg"
        val imageRef = storage.reference.child("images/$fileName")
        
        println("Trying alternative upload to: images/$fileName")
        
        imageRef.putFile(selectedImageUri!!)
            .addOnSuccessListener { taskSnapshot ->
                println("Alternative upload successful")
                imageRef.downloadUrl.addOnSuccessListener { uri ->
                    println("Alternative download URL: $uri")
                    val updatedProfile = profile.copy(profileImageUrl = uri.toString())
                    saveProfileToFirestore(updatedProfile)
                }
                .addOnFailureListener { e ->
                    println("Alternative download URL failed: ${e.message}")
                    Toast.makeText(this, "Image uploaded but failed to get URL. Saving profile without image.", Toast.LENGTH_LONG).show()
                    saveProfileToFirestore(profile)
                }
            }
            .addOnFailureListener { e ->
                println("Alternative upload also failed: ${e.message}")
                Toast.makeText(this, "Image upload failed. Please check Firebase Storage rules. Saving profile without image.", Toast.LENGTH_LONG).show()
                saveProfileToFirestore(profile)
            }
    }

    private fun saveProfileToFirestore(profile: DriverProfile) {
        firestore.collection("driverProfiles").document(driverId!!)
            .set(profile)
            .addOnSuccessListener {
                Toast.makeText(this, "Profile saved successfully!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error saving profile: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
