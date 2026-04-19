package com.example.flyingfoxtaxirideapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.flyingfoxtaxirideapp.databinding.ActivityPassengerProfileBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class PassengerProfileActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPassengerProfileBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private var userId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPassengerProfileBinding.inflate(layoutInflater)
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
        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnEditProfile.setOnClickListener {
            val intent = Intent(this, PassengerEditProfileActivity::class.java)
            startActivity(intent)
        }

        binding.btnChangePassword.setOnClickListener {
            changePassword()
        }

        binding.btnLogout.setOnClickListener {
            auth.signOut()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    private fun loadUserProfile() {
        firestore.collection("users").document(userId!!)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val userData = document.data
                    populateProfile(userData)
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
                populateProfile(userData)
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error creating profile", Toast.LENGTH_SHORT).show()
            }
    }

    private fun populateProfile(userData: Map<String, Any>?) {
        binding.tvName.text = userData?.get("name")?.toString() ?: "Not set"
        binding.tvEmail.text = userData?.get("email")?.toString() ?: "Not set"
        binding.tvPhone.text = userData?.get("phone")?.toString() ?: "Not set"
        binding.tvAddress.text = userData?.get("address")?.toString() ?: "Not set"
        
        val createdAt = userData?.get("createdAt") as? Long
        if (createdAt != null) {
            val date = java.util.Date(createdAt)
            val formatter = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
            binding.tvMemberSince.text = "Member since: ${formatter.format(date)}"
        }
    }

    private fun changePassword() {
        val intent = Intent(this, PassengerChangePasswordActivity::class.java)
        startActivity(intent)
    }
}
