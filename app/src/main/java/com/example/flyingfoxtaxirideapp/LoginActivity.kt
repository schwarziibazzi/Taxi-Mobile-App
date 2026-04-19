package com.example.flyingfoxtaxirideapp

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.flyingfoxtaxirideapp.databinding.ActivityLoginBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var authManager: RealtimeAuthManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        authManager = RealtimeAuthManager.getInstance()
        authManager.initialize(this)

        setupUserTypeDropdown()
        setupClickListeners()
        setupAuthStateObserver()
        
        // Check if email was passed from registration
        val registeredEmail = intent.getStringExtra("registeredEmail")
        if (!registeredEmail.isNullOrEmpty()) {
            binding.etEmail.setText(registeredEmail)
            binding.actvUserType.setText("Passenger", false)
        }
    }
    
    private fun setupAuthStateObserver() {
        lifecycleScope.launch {
            authManager.authState.collect { authState ->
                when (authState) {
                    is AuthState.SignedIn -> {
                        // User is already signed in, navigate to appropriate dashboard
                        navigateToUserDashboard(authState.userProfile.userType)
                    }
                    is AuthState.Error -> {
                        Toast.makeText(this@LoginActivity, authState.message, Toast.LENGTH_SHORT).show()
                    }
                    else -> {
                        // Loading or signed out - stay on login screen
                    }
                }
            }
        }
    }

    private fun setupUserTypeDropdown() {
        val userTypes = listOf("Passenger", "Driver", "Admin")
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, userTypes)
        binding.actvUserType.setAdapter(adapter)
    }

    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            val selectedUserType = binding.actvUserType.text.toString().trim()
            val userType = when (selectedUserType) {
                "Passenger" -> "user"
                "Driver" -> "driver"
                "Admin" -> "admin"
                else -> ""
            }

            if (email.isEmpty() || password.isEmpty() || userType.isEmpty()) {
                Toast.makeText(this, "Please fill all fields and select user type", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            loginUser(email, password, userType)
        }

        binding.btnRegisterPassenger.setOnClickListener {
            val intent = Intent(this, PassengerRegistrationActivity::class.java)
            startActivity(intent)
        }
    }

    private fun loginUser(email: String, password: String, userType: String) {
        authManager.signIn(email, password) { result ->
            when (result) {
                is AuthResult.Success -> {
                    // Get FCM token for push notifications
                    FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val token = task.result
                            // Token will be sent to server by the auth manager
                        }
                    }
                }
                is AuthResult.Error -> {
                    Toast.makeText(this, result.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun registerUser(email: String, password: String, userType: String) {
        println("Starting registration for: $email, type: $userType")
        
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    println("Firebase Auth registration successful")
                    val user = auth.currentUser
                    if (user != null) {
                        println("User created with UID: ${user.uid}")
                        // Save user type to Firestore
                        saveUserType(user.uid, userType, email)
                    } else {
                        println("User is null after successful registration")
                        Toast.makeText(this, "Registration failed: User creation error", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val exception = task.exception
                    println("Registration failed: ${exception?.message}")
                    println("Exception type: ${exception?.javaClass?.simpleName}")
                    
                    val errorMessage = when {
                        exception?.message?.contains("email address is already in use") == true -> 
                            "Email already registered. Please use a different email."
                        exception?.message?.contains("password") == true -> 
                            "Password is too weak. Use at least 6 characters."
                        exception?.message?.contains("network") == true -> 
                            "Network error. Check your internet connection."
                        exception?.message?.contains("timeout") == true -> 
                            "Connection timeout. Please try again."
                        else -> "Registration failed: ${exception?.message ?: "Unknown error"}"
                    }
                    
                    Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                }
            }
    }

    private fun verifyUserType(uid: String, expectedType: String) {
        firestore.collection("users").document(uid)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val userType = document.getString("userType")
                    if (userType == expectedType) {
                        navigateToUserDashboard(expectedType)
                    } else {
                        Toast.makeText(this, "Invalid user type for this account", Toast.LENGTH_SHORT).show()
                        auth.signOut()
                    }
                } else {
                    Toast.makeText(this, "User data not found", Toast.LENGTH_SHORT).show()
                    auth.signOut()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error verifying user type", Toast.LENGTH_SHORT).show()
                auth.signOut()
            }
    }

    private fun saveUserType(uid: String, userType: String, email: String) {
        println("Saving user data to Firestore: UID=$uid, Type=$userType, Email=$email")
        
        val userData = hashMapOf(
            "userType" to userType,
            "email" to email,
            "createdAt" to System.currentTimeMillis()
        )

        firestore.collection("users").document(uid)
            .set(userData)
            .addOnSuccessListener {
                println("User data saved successfully to Firestore")
                Toast.makeText(this, "Registration successful!", Toast.LENGTH_SHORT).show()
                navigateToUserDashboard(userType)
            }
            .addOnFailureListener { exception ->
                println("Failed to save user data: ${exception.message}")
                println("Exception type: ${exception.javaClass.simpleName}")
                
                val errorMessage = when {
                    exception.message?.contains("permission") == true -> 
                        "Permission denied. Check Firestore security rules."
                    exception.message?.contains("network") == true -> 
                        "Network error. Check your internet connection."
                    exception.message?.contains("timeout") == true -> 
                        "Connection timeout. Please try again."
                    else -> "Error saving user data: ${exception.message}"
                }
                
                Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                
                // Sign out the user since we couldn't save their data
                auth.signOut()
            }
    }

    private fun navigateToUserDashboard(userType: String) {
        val intent = when (userType) {
            "user" -> Intent(this, UserDashboardActivity::class.java)
            "driver" -> Intent(this, DriverDashboardActivity::class.java)
            "admin" -> Intent(this, AdminDashboardActivity::class.java)
            else -> Intent(this, MainActivity::class.java)
        }
        startActivity(intent)
        finish()
    }
}
