package com.example.flyingfoxtaxirideapp

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.flyingfoxtaxirideapp.databinding.ActivityAdminAnalyticsBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

data class AnalyticsData(
    val totalUsers: Int = 0,
    val totalDrivers: Int = 0,
    val totalRides: Int = 0,
    val completedRides: Int = 0,
    val totalRevenue: Double = 0.0,
    val todayRides: Int = 0,
    val weekRides: Int = 0,
    val monthRides: Int = 0,
    val averageRating: Double = 0.0,
    val activeDrivers: Int = 0
)

class AdminAnalyticsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAdminAnalyticsBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminAnalyticsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        loadAnalyticsData()
        setupClickListeners()
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnRefresh.setOnClickListener {
            loadAnalyticsData()
        }
    }

    private fun loadAnalyticsData() {
        binding.progressBar.visibility = android.view.View.VISIBLE

        // Load all data in parallel
        val usersTask = firestore.collection("users").get()
        val driversTask = firestore.collection("driverProfiles").get()
        val ridesTask = firestore.collection("rideRequests").get()

        // Wait for all tasks to complete
        val allTasks = listOf(usersTask, driversTask, ridesTask)
        
        usersTask.addOnSuccessListener { usersSnapshot ->
            driversTask.addOnSuccessListener { driversSnapshot ->
                ridesTask.addOnSuccessListener { ridesSnapshot ->
                    val analyticsData = calculateAnalytics(usersSnapshot, driversSnapshot, ridesSnapshot)
                    displayAnalytics(analyticsData)
                    binding.progressBar.visibility = android.view.View.GONE
                }.addOnFailureListener {
                    binding.progressBar.visibility = android.view.View.GONE
                    Toast.makeText(this, "Error loading rides data: ${it.message}", Toast.LENGTH_SHORT).show()
                }
            }.addOnFailureListener {
                binding.progressBar.visibility = android.view.View.GONE
                Toast.makeText(this, "Error loading drivers data: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }.addOnFailureListener {
            binding.progressBar.visibility = android.view.View.GONE
            Toast.makeText(this, "Error loading users data: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun calculateAnalytics(
        usersSnapshot: com.google.firebase.firestore.QuerySnapshot,
        driversSnapshot: com.google.firebase.firestore.QuerySnapshot,
        ridesSnapshot: com.google.firebase.firestore.QuerySnapshot
    ): AnalyticsData {
        val now = System.currentTimeMillis()
        val today = getStartOfDay(now)
        val weekAgo = now - (7 * 24 * 60 * 60 * 1000)
        val monthAgo = now - (30 * 24 * 60 * 60 * 1000)

        var totalRides = 0
        var completedRides = 0
        var totalRevenue = 0.0
        var todayRides = 0
        var weekRides = 0
        var monthRides = 0
        var totalRating = 0.0
        var ratingCount = 0
        var activeDrivers = 0

        // Calculate ride statistics
        for (document in ridesSnapshot) {
            val ride = document.toObject(RideRequest::class.java)
            totalRides++

            if (ride.status == "completed") {
                completedRides++
                totalRevenue += ride.fare

                if (ride.completedAt >= today) {
                    todayRides++
                }
                if (ride.completedAt >= weekAgo) {
                    weekRides++
                }
                if (ride.completedAt >= monthAgo) {
                    monthRides++
                }
            }
        }

        // Calculate driver statistics
        for (document in driversSnapshot) {
            val driver = document.toObject(DriverProfile::class.java)
            if (driver.isAvailable) {
                activeDrivers++
            }
            if (driver.rating > 0) {
                totalRating += driver.rating
                ratingCount++
            }
        }

        val averageRating = if (ratingCount > 0) totalRating / ratingCount else 0.0

        return AnalyticsData(
            totalUsers = usersSnapshot.size(),
            totalDrivers = driversSnapshot.size(),
            totalRides = totalRides,
            completedRides = completedRides,
            totalRevenue = totalRevenue,
            todayRides = todayRides,
            weekRides = weekRides,
            monthRides = monthRides,
            averageRating = averageRating,
            activeDrivers = activeDrivers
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

    private fun displayAnalytics(analytics: AnalyticsData) {
        // Overview stats
        binding.tvTotalUsers.text = analytics.totalUsers.toString()
        binding.tvTotalDrivers.text = analytics.totalDrivers.toString()
        binding.tvTotalRides.text = analytics.totalRides.toString()
        binding.tvCompletedRides.text = analytics.completedRides.toString()
        binding.tvTotalRevenue.text = String.format("K %.2f", analytics.totalRevenue)
        binding.tvActiveDrivers.text = analytics.activeDrivers.toString()
        binding.tvAverageRating.text = String.format("%.1f", analytics.averageRating)

        // Period stats
        binding.tvTodayRides.text = analytics.todayRides.toString()
        binding.tvWeekRides.text = analytics.weekRides.toString()
        binding.tvMonthRides.text = analytics.monthRides.toString()

        // Calculate completion rate
        val completionRate = if (analytics.totalRides > 0) {
            (analytics.completedRides.toDouble() / analytics.totalRides * 100)
        } else 0.0
        binding.tvCompletionRate.text = String.format("%.1f%%", completionRate)

        // Calculate average revenue per ride
        val avgRevenuePerRide = if (analytics.completedRides > 0) {
            analytics.totalRevenue / analytics.completedRides
        } else 0.0
        binding.tvAvgRevenuePerRide.text = String.format("K %.2f", avgRevenuePerRide)
    }
}
