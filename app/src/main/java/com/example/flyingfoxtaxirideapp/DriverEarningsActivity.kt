package com.example.flyingfoxtaxirideapp

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.flyingfoxtaxirideapp.databinding.ActivityDriverEarningsBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.*

data class EarningsData(
    val totalEarnings: Double = 0.0,
    val todayEarnings: Double = 0.0,
    val weekEarnings: Double = 0.0,
    val monthEarnings: Double = 0.0,
    val totalRides: Int = 0,
    val completedRides: Int = 0,
    val averageFare: Double = 0.0
)

class DriverEarningsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDriverEarningsBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDriverEarningsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        loadEarningsData()
        setupClickListeners()
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnRefresh.setOnClickListener {
            loadEarningsData()
        }
    }

    private fun loadEarningsData() {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show()
            return
        }

        binding.progressBar.visibility = android.view.View.VISIBLE

        // Get completed rides for this driver
        firestore.collection("rideRequests")
            .whereEqualTo("driverId", currentUser.uid)
            .whereEqualTo("status", "completed")
            .get()
            .addOnSuccessListener { documents ->
                val earningsData = calculateEarnings(documents)
                displayEarnings(earningsData)
                binding.progressBar.visibility = android.view.View.GONE
            }
            .addOnFailureListener {
                binding.progressBar.visibility = android.view.View.GONE
                Toast.makeText(this, "Error loading earnings: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun calculateEarnings(documents: com.google.firebase.firestore.QuerySnapshot): EarningsData {
        val now = System.currentTimeMillis()
        val today = getStartOfDay(now)
        val weekAgo = now - (7 * 24 * 60 * 60 * 1000)
        val monthAgo = now - (30 * 24 * 60 * 60 * 1000)

        var totalEarnings = 0.0
        var todayEarnings = 0.0
        var weekEarnings = 0.0
        var monthEarnings = 0.0
        var totalRides = 0
        var completedRides = 0

        for (document in documents) {
            val ride = document.toObject(RideRequest::class.java)
            val fare = ride.fare
            val completedAt = ride.completedAt

            totalEarnings += fare
            totalRides++
            completedRides++

            if (completedAt >= today) {
                todayEarnings += fare
            }
            if (completedAt >= weekAgo) {
                weekEarnings += fare
            }
            if (completedAt >= monthAgo) {
                monthEarnings += fare
            }
        }

        val averageFare = if (completedRides > 0) totalEarnings / completedRides else 0.0

        return EarningsData(
            totalEarnings = totalEarnings,
            todayEarnings = todayEarnings,
            weekEarnings = weekEarnings,
            monthEarnings = monthEarnings,
            totalRides = totalRides,
            completedRides = completedRides,
            averageFare = averageFare
        )
    }

    private fun getStartOfDay(timestamp: Long): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = timestamp
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun displayEarnings(earnings: EarningsData) {
        binding.tvTotalEarnings.text = String.format("K %.2f", earnings.totalEarnings)
        binding.tvTodayEarnings.text = String.format("K %.2f", earnings.todayEarnings)
        binding.tvWeekEarnings.text = String.format("K %.2f", earnings.weekEarnings)
        binding.tvMonthEarnings.text = String.format("K %.2f", earnings.monthEarnings)
        binding.tvTotalRides.text = earnings.totalRides.toString()
        binding.tvCompletedRides.text = earnings.completedRides.toString()
        binding.tvAverageFare.text = String.format("K %.2f", earnings.averageFare)

        // Calculate completion rate
        val completionRate = if (earnings.totalRides > 0) {
            (earnings.completedRides.toDouble() / earnings.totalRides * 100)
        } else 0.0
        binding.tvCompletionRate.text = String.format("%.1f%%", completionRate)
    }
}
