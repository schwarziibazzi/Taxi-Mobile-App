package com.example.flyingfoxtaxirideapp

data class RideRequest(
    var rideId: String = "",
    val passengerId: String = "",
    val passengerName: String = "",
    val passengerPhone: String = "",
    val pickupLocation: String = "",
    val destination: String = "",
    val fare: Double = 0.0,
    val distance: Double = 0.0,
    val estimatedTime: Int = 0,
    val status: String = "pending", // pending, accepted, declined, completed, cancelled
    val requestedAt: Long = System.currentTimeMillis(),
    val acceptedAt: Long = 0,
    val startedAt: Long = 0,
    val completedAt: Long = 0,
    val driverId: String = "",
    val driverName: String = "",
    val driverPhone: String = "",
    val vehicleModel: String = "",
    val vehicleNumber: String = "",
    val paymentMethod: String = "cash", // cash, card, digital
    val specialInstructions: String = ""
)
