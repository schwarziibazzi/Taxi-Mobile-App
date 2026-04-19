package com.example.flyingfoxtaxirideapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.flyingfoxtaxirideapp.databinding.ActivityPassengerRegistrationBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class PassengerRegistrationActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPassengerRegistrationBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPassengerRegistrationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        setupClickListeners()
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnRegister.setOnClickListener {
            registerPassenger()
        }

        binding.btnLogin.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        }
    }

    private fun registerPassenger() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        val confirmPassword = binding.etConfirmPassword.text.toString().trim()

        // Validation
        if (name.isEmpty() || email.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
            return
        }

        if (password.length < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
            return
        }

        if (password != confirmPassword) {
            Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show()
            return
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Please enter a valid email address", Toast.LENGTH_SHORT).show()
            return
        }

        // Show progress
        binding.progressBar.visibility = android.view.View.VISIBLE
        binding.btnRegister.isEnabled = false

        // Create user account
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    println("Firebase Auth registration successful")
                    val user = auth.currentUser
                    if (user != null) {
                        println("User created with UID: ${user.uid}")
                        savePassengerData(user.uid, name, email)
                    } else {
                        println("User is null after successful registration")
                        Toast.makeText(this, "Registration failed: User creation error", Toast.LENGTH_SHORT).show()
                        binding.progressBar.visibility = android.view.View.GONE
                        binding.btnRegister.isEnabled = true
                    }
                } else {
                    val exception = task.exception
                    println("Registration failed: ${exception?.message}")
                    println("Exception type: ${exception?.javaClass?.simpleName}")
                    val errorMessage = when {
                        exception?.message?.contains("email address is already in use") == true -> "Email already registered. Please use a different email."
                        exception?.message?.contains("password") == true -> "Password is too weak. Use at least 6 characters."
                        exception?.message?.contains("network") == true -> "Network error. Check your internet connection."
                        exception?.message?.contains("timeout") == true -> "Connection timeout. Please try again."
                        else -> "Registration failed: ${exception?.message ?: "Unknown error"}"
                    }
                    Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                    binding.progressBar.visibility = android.view.View.GONE
                    binding.btnRegister.isEnabled = true
                }
            }
    }

    private fun savePassengerData(uid: String, name: String, email: String) {
        val userData = hashMapOf(
            "name" to name,
            "email" to email,
            "userType" to "user",
            "phone" to "",
            "address" to "",
            "createdAt" to System.currentTimeMillis()
        )

        firestore.collection("users").document(uid)
            .set(userData)
            .addOnSuccessListener {
                println("Passenger data saved successfully to Firestore")
                Toast.makeText(this, "Registration successful! Please login to continue.", Toast.LENGTH_LONG).show()
                
                // Navigate to login page
                val intent = Intent(this, LoginActivity::class.java)
                intent.putExtra("registeredEmail", email)
                startActivity(intent)
                finish()
            }
            .addOnFailureListener { exception ->
                println("Failed to save passenger data: ${exception.message}")
                println("Exception type: ${exception.javaClass.simpleName}")
                val errorMessage = when {
                    exception.message?.contains("permission") == true -> "Permission denied. Check Firestore security rules."
                    exception.message?.contains("network") == true -> "Network error. Check your internet connection."
                    exception.message?.contains("timeout") == true -> "Connection timeout. Please try again."
                    else -> "Error saving user data: ${exception.message}"
                }
                Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                auth.signOut()
                binding.progressBar.visibility = android.view.View.GONE
                binding.btnRegister.isEnabled = true
            }
    }
}
