package com.example.flyingfoxtaxirideapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.flyingfoxtaxirideapp.databinding.ActivityAdminDashboardBinding
import com.google.firebase.auth.FirebaseAuth
class AdminDashboardActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAdminDashboardBinding
    private lateinit var auth: FirebaseAuth
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        auth = FirebaseAuth.getInstance()
        setupClickListeners()
    }
    private fun setupClickListeners() {
        binding.btnManageDrivers.setOnClickListener {
            val intent = Intent(this, AdminDriverManagementActivity::class.java)
            startActivity(intent)
        }

        binding.btnViewRides.setOnClickListener {
            val intent = Intent(this, AdminRideMonitoringActivity::class.java)
            startActivity(intent)
        }

        binding.btnAnalytics.setOnClickListener {
            val intent = Intent(this, AdminAnalyticsActivity::class.java)
            startActivity(intent)
        }

        binding.btnSettings.setOnClickListener {
            val intent = Intent(this, AdminSystemSettingsActivity::class.java)
            startActivity(intent)
        }
        binding.btnLogout.setOnClickListener {
            auth.signOut()
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
}
