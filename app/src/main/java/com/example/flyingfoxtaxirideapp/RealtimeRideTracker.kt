package com.example.flyingfoxtaxirideapp

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class RealtimeRideTracker private constructor() {
    
    private val firestore = FirebaseFirestore.getInstance()
    private var rideListener: ListenerRegistration? = null
    private var driverLocationListener: ListenerRegistration? = null
    
    private val _rideStatus = MutableStateFlow<RideStatus?>(null)
    val rideStatus: StateFlow<RideStatus?> = _rideStatus.asStateFlow()
    
    private val _driverLocation = MutableStateFlow<DriverLocation?>(null)
    val driverLocation: StateFlow<DriverLocation?> = _driverLocation.asStateFlow()
    
    private val _estimatedArrival = MutableStateFlow<Long?>(null)
    val estimatedArrival: StateFlow<Long?> = _estimatedArrival.asStateFlow()
    
    companion object {
        @Volatile
        private var INSTANCE: RealtimeRideTracker? = null
        
        fun getInstance(): RealtimeRideTracker {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: RealtimeRideTracker().also { INSTANCE = it }
            }
        }
    }
    
    fun startTrackingRide(rideId: String) {
        // Listen to ride status changes
        rideListener = firestore.collection("rides").document(rideId)
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    println("Error listening to ride: ${exception.message}")
                    return@addSnapshotListener
                }
                
                if (snapshot != null && snapshot.exists()) {
                    val ride = snapshot.toObject(Ride::class.java)
                    if (ride != null) {
                        val status = RideStatus(
                            rideId = ride.rideId,
                            status = ride.status,
                            driverId = ride.driverId,
                            driverName = ride.driverName,
                            pickupLocation = ride.pickupLocation,
                            destination = ride.destination,
                            fare = ride.fare,
                            estimatedTime = ride.estimatedTime,
                            actualTime = ride.actualTime,
                            createdAt = ride.createdAt,
                            startedAt = ride.startedAt,
                            completedAt = ride.completedAt
                        )
                        
                        _rideStatus.value = status
                        
                        // Start tracking driver location if driver is assigned
                        if (ride.driverId.isNotEmpty()) {
                            startTrackingDriverLocation(ride.driverId)
                        }
                    }
                }
            }
    }
    
    private fun startTrackingDriverLocation(driverId: String) {
        driverLocationListener = firestore.collection("userLocations").document(driverId)
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    println("Error listening to driver location: ${exception.message}")
                    return@addSnapshotListener
                }
                
                if (snapshot != null && snapshot.exists()) {
                    val geoPoint = snapshot.getGeoPoint("location")
                    val timestamp = snapshot.getLong("timestamp") ?: 0
                    val accuracy = snapshot.getDouble("accuracy") ?: 0.0
                    val speed = snapshot.getDouble("speed") ?: 0.0
                    val bearing = snapshot.getDouble("bearing") ?: 0.0
                    
                    if (geoPoint != null) {
                        val location = DriverLocation(
                            userId = driverId,
                            latitude = geoPoint.latitude,
                            longitude = geoPoint.longitude,
                            timestamp = timestamp,
                            distance = 0.0, // Will be calculated separately
                            accuracy = accuracy,
                            speed = speed,
                            bearing = bearing
                        )
                        
                        _driverLocation.value = location
                        
                        // Calculate estimated arrival time
                        calculateEstimatedArrival(location)
                    }
                }
            }
    }
    
    private fun calculateEstimatedArrival(driverLocation: DriverLocation) {
        val rideStatus = _rideStatus.value
        if (rideStatus != null) {
            // This is a simplified calculation
            // In a real app, you'd use Google Maps API for accurate routing
            val currentTime = System.currentTimeMillis()
            val estimatedTime = when (rideStatus.status) {
                "accepted" -> currentTime + (rideStatus.estimatedTime * 60 * 1000) // Convert minutes to milliseconds
                "in_progress" -> {
                    // Calculate based on driver's current speed and distance
                    val remainingTime = if (driverLocation.speed > 0) {
                        // Estimate based on current speed
                        (rideStatus.estimatedTime * 60 * 1000) / 2 // Rough estimate
                    } else {
                        rideStatus.estimatedTime * 60 * 1000
                    }
                    currentTime + remainingTime
                }
                else -> currentTime + (rideStatus.estimatedTime * 60 * 1000)
            }
            
            _estimatedArrival.value = estimatedTime
        }
    }
    
    fun updateRideStatus(rideId: String, status: String, additionalData: Map<String, Any> = emptyMap()) {
        val updates = mutableMapOf<String, Any>(
            "status" to status,
            "updatedAt" to System.currentTimeMillis()
        )
        
        when (status) {
            "accepted" -> {
                updates["acceptedAt"] = System.currentTimeMillis()
            }
            "in_progress" -> {
                updates["startedAt"] = System.currentTimeMillis()
            }
            "completed" -> {
                updates["completedAt"] = System.currentTimeMillis()
            }
        }
        
        updates.putAll(additionalData)
        
        firestore.collection("rides").document(rideId)
            .update(updates)
            .addOnSuccessListener {
                println("Ride status updated to: $status")
            }
            .addOnFailureListener { exception ->
                println("Failed to update ride status: ${exception.message}")
            }
    }
    
    fun assignDriver(rideId: String, driverId: String, driverName: String, driverPhone: String, vehicleInfo: String) {
        val updates = mapOf(
            "driverId" to driverId,
            "driverName" to driverName,
            "driverPhone" to driverPhone,
            "vehicleInfo" to vehicleInfo,
            "assignedAt" to System.currentTimeMillis()
        )
        
        updateRideStatus(rideId, "accepted", updates)
    }
    
    fun startRide(rideId: String) {
        updateRideStatus(rideId, "in_progress")
    }
    
    fun completeRide(rideId: String, actualFare: Double? = null, rating: Double? = null, feedback: String? = null) {
        val additionalData = mutableMapOf<String, Any>()
        
        actualFare?.let { additionalData["actualFare"] = it }
        rating?.let { additionalData["rating"] = it }
        feedback?.let { additionalData["feedback"] = it }
        
        updateRideStatus(rideId, "completed", additionalData)
    }
    
    fun cancelRide(rideId: String, reason: String? = null) {
        val additionalData = mutableMapOf<String, Any>()
        reason?.let { additionalData["cancellationReason"] = it }
        
        updateRideStatus(rideId, "cancelled", additionalData)
    }
    
    fun stopTracking() {
        rideListener?.remove()
        driverLocationListener?.remove()
        rideListener = null
        driverLocationListener = null
        
        _rideStatus.value = null
        _driverLocation.value = null
        _estimatedArrival.value = null
    }
    
    fun getRideHistory(userId: String, userType: String, onResult: (List<RideStatus>) -> Unit) {
        val collection = if (userType == "driver") "rides" else "rides"
        val field = if (userType == "driver") "driverId" else "passengerId"
        
        firestore.collection(collection)
            .whereEqualTo(field, userId)
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(50)
            .get()
            .addOnSuccessListener { documents ->
                val rides = documents.mapNotNull { document ->
                    val ride = document.toObject(Ride::class.java)
                    RideStatus(
                        rideId = ride.rideId,
                        status = ride.status,
                        driverId = ride.driverId,
                        driverName = ride.driverName,
                        pickupLocation = ride.pickupLocation,
                        destination = ride.destination,
                        fare = ride.fare,
                        estimatedTime = ride.estimatedTime,
                        actualTime = ride.actualTime,
                        createdAt = ride.createdAt,
                        startedAt = ride.startedAt,
                        completedAt = ride.completedAt
                    )
                }
                onResult(rides)
            }
            .addOnFailureListener { exception ->
                println("Failed to get ride history: ${exception.message}")
                onResult(emptyList())
            }
    }
}

data class RideStatus(
    val rideId: String,
    val status: String,
    val driverId: String,
    val driverName: String,
    val pickupLocation: String,
    val destination: String,
    val fare: Double,
    val estimatedTime: Int,
    val actualTime: Int,
    val createdAt: Long,
    val startedAt: Long,
    val completedAt: Long
)

