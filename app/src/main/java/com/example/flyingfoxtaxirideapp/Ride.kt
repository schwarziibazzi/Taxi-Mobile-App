package com.example.flyingfoxtaxirideapp

import java.util.Date

data class Ride(
    val rideId: String = "",
    val passengerId: String = "",
    val driverId: String = "",
    val passengerName: String = "",
    val driverName: String = "",
    val pickupLocation: String = "",
    val destination: String = "",
    val fare: Double = 0.0,
    val distance: Double = 0.0,
    val estimatedTime: Int = 0,
    val actualTime: Int = 0,
    val status: String = "pending", // pending, accepted, in_progress, completed, cancelled
    val createdAt: Long = System.currentTimeMillis(),
    val startedAt: Long = 0,
    val completedAt: Long = 0,
    val paymentMethod: String = "cash", // cash, card, digital
    val paymentStatus: String = "pending", // pending, paid, failed
    val rating: Double = 0.0,
    val feedback: String = "",
    val driverLocation: String = "",
    val passengerLocation: String = ""
)
