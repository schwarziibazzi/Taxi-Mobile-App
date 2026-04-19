package com.example.flyingfoxtaxirideapp

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.flyingfoxtaxirideapp.databinding.ActivityAdminSystemSettingsBinding
import com.google.firebase.firestore.FirebaseFirestore

class AdminSystemSettingsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAdminSystemSettingsBinding
    private lateinit var firestore: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminSystemSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firestore = FirebaseFirestore.getInstance()
        setupClickListeners()
        loadCurrentSettings()
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnSaveFareSettings.setOnClickListener {
            saveFareSettings()
        }

        binding.btnSaveAppSettings.setOnClickListener {
            saveAppSettings()
        }

        binding.btnSaveNotificationSettings.setOnClickListener {
            saveNotificationSettings()
        }

        binding.btnResetToDefaults.setOnClickListener {
            resetToDefaults()
        }

        binding.btnTestNotification.setOnClickListener {
            testNotification()
        }
    }

    private fun loadCurrentSettings() {
        // Load fare settings
        firestore.collection("systemSettings").document("fareSettings")
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val baseFare = document.getDouble("baseFare") ?: 2.50
                    val costPerKm = document.getDouble("costPerKm") ?: 1.20
                    val costPerMinute = document.getDouble("costPerMinute") ?: 0.30
                    val minimumFare = document.getDouble("minimumFare") ?: 5.00

                    binding.etBaseFare.setText(baseFare.toString())
                    binding.etCostPerKm.setText(costPerKm.toString())
                    binding.etCostPerMinute.setText(costPerMinute.toString())
                    binding.etMinimumFare.setText(minimumFare.toString())
                }
            }

        // Load app settings
        firestore.collection("systemSettings").document("appSettings")
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val appName = document.getString("appName") ?: "DWU Taxi Service"
                    val supportEmail = document.getString("supportEmail") ?: "support@dwutaxi.com"
                    val supportPhone = document.getString("supportPhone") ?: "+1-234-567-8900"
                    val maxRideDistance = document.getDouble("maxRideDistance") ?: 50.0
                    val driverTimeout = document.getLong("driverTimeout") ?: 300L

                    binding.etAppName.setText(appName)
                    binding.etSupportEmail.setText(supportEmail)
                    binding.etSupportPhone.setText(supportPhone)
                    binding.etMaxRideDistance.setText(maxRideDistance.toString())
                    binding.etDriverTimeout.setText(driverTimeout.toString())
                }
            }

        // Load notification settings
        firestore.collection("systemSettings").document("notificationSettings")
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val rideNotifications = document.getBoolean("rideNotifications") ?: true
                    val paymentNotifications = document.getBoolean("paymentNotifications") ?: true
                    val systemNotifications = document.getBoolean("systemNotifications") ?: true
                    val emailNotifications = document.getBoolean("emailNotifications") ?: true

                    binding.switchRideNotifications.isChecked = rideNotifications
                    binding.switchPaymentNotifications.isChecked = paymentNotifications
                    binding.switchSystemNotifications.isChecked = systemNotifications
                    binding.switchEmailNotifications.isChecked = emailNotifications
                }
            }
    }

    private fun saveFareSettings() {
        val baseFare = binding.etBaseFare.text.toString().toDoubleOrNull() ?: 2.50
        val costPerKm = binding.etCostPerKm.text.toString().toDoubleOrNull() ?: 1.20
        val costPerMinute = binding.etCostPerMinute.text.toString().toDoubleOrNull() ?: 0.30
        val minimumFare = binding.etMinimumFare.text.toString().toDoubleOrNull() ?: 5.00

        val fareSettings = hashMapOf(
            "baseFare" to baseFare,
            "costPerKm" to costPerKm,
            "costPerMinute" to costPerMinute,
            "minimumFare" to minimumFare,
            "lastUpdated" to System.currentTimeMillis()
        )

        firestore.collection("systemSettings").document("fareSettings")
            .set(fareSettings)
            .addOnSuccessListener {
                Toast.makeText(this, "Fare settings saved successfully!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to save fare settings: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun saveAppSettings() {
        val appName = binding.etAppName.text.toString().trim()
        val supportEmail = binding.etSupportEmail.text.toString().trim()
        val supportPhone = binding.etSupportPhone.text.toString().trim()
        val maxRideDistance = binding.etMaxRideDistance.text.toString().toDoubleOrNull() ?: 50.0
        val driverTimeout = binding.etDriverTimeout.text.toString().toLongOrNull() ?: 300L

        if (appName.isEmpty() || supportEmail.isEmpty() || supportPhone.isEmpty()) {
            Toast.makeText(this, "Please fill in all required fields", Toast.LENGTH_SHORT).show()
            return
        }

        val appSettings = hashMapOf(
            "appName" to appName,
            "supportEmail" to supportEmail,
            "supportPhone" to supportPhone,
            "maxRideDistance" to maxRideDistance,
            "driverTimeout" to driverTimeout,
            "lastUpdated" to System.currentTimeMillis()
        )

        firestore.collection("systemSettings").document("appSettings")
            .set(appSettings)
            .addOnSuccessListener {
                Toast.makeText(this, "App settings saved successfully!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to save app settings: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun saveNotificationSettings() {
        val rideNotifications = binding.switchRideNotifications.isChecked
        val paymentNotifications = binding.switchPaymentNotifications.isChecked
        val systemNotifications = binding.switchSystemNotifications.isChecked
        val emailNotifications = binding.switchEmailNotifications.isChecked

        val notificationSettings = hashMapOf(
            "rideNotifications" to rideNotifications,
            "paymentNotifications" to paymentNotifications,
            "systemNotifications" to systemNotifications,
            "emailNotifications" to emailNotifications,
            "lastUpdated" to System.currentTimeMillis()
        )

        firestore.collection("systemSettings").document("notificationSettings")
            .set(notificationSettings)
            .addOnSuccessListener {
                Toast.makeText(this, "Notification settings saved successfully!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to save notification settings: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun resetToDefaults() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Reset to Defaults")
            .setMessage("Are you sure you want to reset all settings to default values? This action cannot be undone.")
            .setPositiveButton("Reset") { _, _ ->
                resetAllSettings()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun resetAllSettings() {
        // Reset fare settings
        val defaultFareSettings = hashMapOf(
            "baseFare" to 2.50,
            "costPerKm" to 1.20,
            "costPerMinute" to 0.30,
            "minimumFare" to 5.00,
            "lastUpdated" to System.currentTimeMillis()
        )

        // Reset app settings
        val defaultAppSettings = hashMapOf(
            "appName" to "DWU Taxi Service",
            "supportEmail" to "support@dwutaxi.com",
            "supportPhone" to "+1-234-567-8900",
            "maxRideDistance" to 50.0,
            "driverTimeout" to 300L,
            "lastUpdated" to System.currentTimeMillis()
        )

        // Reset notification settings
        val defaultNotificationSettings = hashMapOf(
            "rideNotifications" to true,
            "paymentNotifications" to true,
            "systemNotifications" to true,
            "emailNotifications" to true,
            "lastUpdated" to System.currentTimeMillis()
        )

        firestore.collection("systemSettings").document("fareSettings").set(defaultFareSettings)
        firestore.collection("systemSettings").document("appSettings").set(defaultAppSettings)
        firestore.collection("systemSettings").document("notificationSettings").set(defaultNotificationSettings)
            .addOnSuccessListener {
                Toast.makeText(this, "All settings reset to defaults!", Toast.LENGTH_SHORT).show()
                loadCurrentSettings()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to reset settings: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun testNotification() {
        Toast.makeText(this, "Test notification sent! (This would send a real notification in production)", Toast.LENGTH_LONG).show()
    }
}
