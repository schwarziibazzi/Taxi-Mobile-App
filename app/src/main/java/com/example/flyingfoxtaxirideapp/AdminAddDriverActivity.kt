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
import com.example.flyingfoxtaxirideapp.databinding.ActivityAdminAddDriverBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import java.util.*

class AdminAddDriverActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAdminAddDriverBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var storage: FirebaseStorage
    private var selectedImageUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminAddDriverBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()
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

        // Generate default password
        val defaultPassword = generateDefaultPassword()
        
        val driverId = UUID.randomUUID().toString()
        val profile = DriverProfile(
            driverId = driverId,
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
            isAvailable = true,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )

        // Create Firebase Auth account for driver
        createDriverAccount(email, defaultPassword, profile)
    }

    private fun generateDefaultPassword(): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
        val random = Random()
        return (1..8)
            .map { chars[random.nextInt(chars.length)] }
            .joinToString("")
    }

    private fun createDriverAccount(email: String, password: String, driverProfile: DriverProfile) {
        binding.progressBar.visibility = android.view.View.VISIBLE
        binding.btnSave.isEnabled = false

        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                val userId = auth.currentUser?.uid
                if (userId != null) {
                    // Save driver profile
                    val profileData = hashMapOf(
                        "name" to driverProfile.name,
                        "email" to driverProfile.email,
                        "phone" to driverProfile.phone,
                        "licenseNumber" to driverProfile.licenseNumber,
                        "vehicleModel" to driverProfile.vehicleModel,
                        "vehicleNumber" to driverProfile.vehicleNumber,
                        "experience" to driverProfile.yearsOfExperience,
                        "rating" to 0.0,
                        "isAvailable" to driverProfile.isAvailable,
                        "userType" to "driver",
                        "createdAt" to System.currentTimeMillis(),
                        "defaultPassword" to password,
                        "passwordChanged" to false
                    )

                    firestore.collection("driverProfiles").document(userId)
                        .set(profileData)
                        .addOnSuccessListener {
                            // Also save to users collection
                            val userData = hashMapOf(
                                "name" to driverProfile.name,
                                "email" to driverProfile.email,
                                "userType" to "driver",
                                "createdAt" to System.currentTimeMillis()
                            )

                            firestore.collection("users").document(userId)
                                .set(userData)
                                .addOnSuccessListener {
                                    binding.progressBar.visibility = android.view.View.GONE
                                    binding.btnSave.isEnabled = true
                                    
                                    // Show success message with default password
                                    showDriverCredentials(email, password)
                                }
                                .addOnFailureListener { e ->
                                    binding.progressBar.visibility = android.view.View.GONE
                                    binding.btnSave.isEnabled = true
                                    Toast.makeText(this, "Error saving user data: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                        }
                        .addOnFailureListener { e ->
                            binding.progressBar.visibility = android.view.View.GONE
                            binding.btnSave.isEnabled = true
                            Toast.makeText(this, "Error saving driver profile: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                } else {
                    binding.progressBar.visibility = android.view.View.GONE
                    binding.btnSave.isEnabled = true
                    Toast.makeText(this, "Error creating driver account", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = android.view.View.GONE
                binding.btnSave.isEnabled = true
                Toast.makeText(this, "Error creating driver account: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showDriverCredentials(email: String, password: String) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Driver Account Created Successfully!")
            .setMessage("Driver has been registered successfully.\n\n" +
                    "Email: $email\n" +
                    "Default Password: $password\n\n" +
                    "Please provide these credentials to the driver. " +
                    "They should change their password after first login.")
            .setPositiveButton("OK") { _, _ ->
                finish()
            }
            .setCancelable(false)
            .show()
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
            val fileName = "driver_${profile.driverId}_${System.currentTimeMillis()}.jpg"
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
        firestore.collection("driverProfiles").document(profile.driverId)
            .set(profile)
            .addOnSuccessListener {
                Toast.makeText(this, "Driver added successfully!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error adding driver: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
