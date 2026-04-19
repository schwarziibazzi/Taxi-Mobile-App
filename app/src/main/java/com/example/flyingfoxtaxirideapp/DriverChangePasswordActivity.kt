package com.example.flyingfoxtaxirideapp

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.flyingfoxtaxirideapp.databinding.ActivityDriverChangePasswordBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.firestore.FirebaseFirestore

class DriverChangePasswordActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDriverChangePasswordBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDriverChangePasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        setupClickListeners()
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnChangePassword.setOnClickListener {
            changePassword()
        }

        binding.btnCancel.setOnClickListener {
            finish()
        }
    }

    private fun changePassword() {
        val currentPassword = binding.etCurrentPassword.text.toString().trim()
        val newPassword = binding.etNewPassword.text.toString().trim()
        val confirmPassword = binding.etConfirmPassword.text.toString().trim()

        // Validation
        if (currentPassword.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
            return
        }

        if (newPassword.length < 6) {
            Toast.makeText(this, "New password must be at least 6 characters", Toast.LENGTH_SHORT).show()
            return
        }

        if (newPassword != confirmPassword) {
            Toast.makeText(this, "New passwords do not match", Toast.LENGTH_SHORT).show()
            return
        }

        if (currentPassword == newPassword) {
            Toast.makeText(this, "New password must be different from current password", Toast.LENGTH_SHORT).show()
            return
        }

        // Show progress
        binding.progressBar.visibility = android.view.View.VISIBLE
        binding.btnChangePassword.isEnabled = false

        val user = auth.currentUser
        if (user != null && user.email != null) {
            // Re-authenticate user
            val credential = EmailAuthProvider.getCredential(user.email!!, currentPassword)
            user.reauthenticate(credential)
                .addOnSuccessListener {
                    // Update password
                    user.updatePassword(newPassword)
                        .addOnSuccessListener {
                            // Update password changed status in Firestore
                            updatePasswordChangedStatus()
                        }
                        .addOnFailureListener { e ->
                            binding.progressBar.visibility = android.view.View.GONE
                            binding.btnChangePassword.isEnabled = true
                            Toast.makeText(this, "Failed to change password: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                }
                .addOnFailureListener { e ->
                    binding.progressBar.visibility = android.view.View.GONE
                    binding.btnChangePassword.isEnabled = true
                    Toast.makeText(this, "Current password is incorrect: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        } else {
            binding.progressBar.visibility = android.view.View.GONE
            binding.btnChangePassword.isEnabled = true
            Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updatePasswordChangedStatus() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            firestore.collection("driverProfiles").document(currentUser.uid)
                .update("passwordChanged", true)
                .addOnSuccessListener {
                    binding.progressBar.visibility = android.view.View.GONE
                    binding.btnChangePassword.isEnabled = true
                    Toast.makeText(this, "Password changed successfully!", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener { e ->
                    binding.progressBar.visibility = android.view.View.GONE
                    binding.btnChangePassword.isEnabled = true
                    Toast.makeText(this, "Password changed but failed to update status: ${e.message}", Toast.LENGTH_SHORT).show()
                    finish()
                }
        } else {
            binding.progressBar.visibility = android.view.View.GONE
            binding.btnChangePassword.isEnabled = true
            Toast.makeText(this, "Password changed successfully!", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
