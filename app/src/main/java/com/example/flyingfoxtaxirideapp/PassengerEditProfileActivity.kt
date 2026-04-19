package com.example.flyingfoxtaxirideapp

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.flyingfoxtaxirideapp.databinding.ActivityPassengerEditProfileBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class PassengerEditProfileActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPassengerEditProfileBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private var userId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPassengerEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        userId = auth.currentUser?.uid

        if (userId != null) {
            loadUserProfile()
        } else {
            Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show()
            finish()
        }

        setupClickListeners()
    }

    private fun setupClickListeners() {
        binding.btnSave.setOnClickListener {
            saveProfile()
        }

        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnCancel.setOnClickListener {
            finish()
        }
    }

    private fun loadUserProfile() {
        firestore.collection("users").document(userId!!)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val userData = document.data
                    populateFields(userData)
                } else {
                    // Create user profile if it doesn't exist
                    createUserProfile()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error loading profile", Toast.LENGTH_SHORT).show()
            }
    }

    private fun createUserProfile() {
        val currentUser = auth.currentUser
        val userData = hashMapOf(
            "name" to (currentUser?.displayName ?: ""),
            "email" to (currentUser?.email ?: ""),
            "phone" to "",
            "address" to "",
            "userType" to "user",
            "createdAt" to System.currentTimeMillis()
        )

        firestore.collection("users").document(userId!!)
            .set(userData)
            .addOnSuccessListener {
                populateFields(userData)
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error creating profile", Toast.LENGTH_SHORT).show()
            }
    }

    private fun populateFields(userData: Map<String, Any>?) {
        binding.etName.setText(userData?.get("name")?.toString() ?: "")
        binding.etEmail.setText(userData?.get("email")?.toString() ?: "")
        binding.etPhone.setText(userData?.get("phone")?.toString() ?: "")
        binding.etAddress.setText(userData?.get("address")?.toString() ?: "")
    }

    private fun saveProfile() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        val address = binding.etAddress.text.toString().trim()

        if (name.isEmpty() || email.isEmpty()) {
            Toast.makeText(this, "Please fill in name and email", Toast.LENGTH_SHORT).show()
            return
        }

        val userData = hashMapOf(
            "name" to name,
            "email" to email,
            "phone" to phone,
            "address" to address,
            "updatedAt" to System.currentTimeMillis()
        )

        firestore.collection("users").document(userId!!)
            .update(userData as Map<String, Any>)
            .addOnSuccessListener {
                Toast.makeText(this, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error updating profile: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
