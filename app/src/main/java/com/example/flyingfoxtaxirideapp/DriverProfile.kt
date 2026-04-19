package com.example.flyingfoxtaxirideapp

data class DriverProfile(
    var driverId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val licenseNumber: String = "",
    val vehicleModel: String = "",
    val vehicleNumber: String = "",
    val rating: Double = 0.0,
    val totalRides: Int = 0,
    val yearsOfExperience: Int = 0,
    val profileImageUrl: String = "",
    val profileImagePath: String = "",
    var isAvailable: Boolean = false,
    val currentLocation: String = "",
    val languages: List<String> = emptyList(),
    val specialties: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
