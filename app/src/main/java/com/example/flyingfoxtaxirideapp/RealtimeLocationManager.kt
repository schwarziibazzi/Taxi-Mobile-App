package com.example.flyingfoxtaxirideapp

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.*
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.GeoPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class RealtimeLocationManager private constructor() {
    
    private var fusedLocationClient: FusedLocationProviderClient? = null
    private var locationCallback: LocationCallback? = null
    private val firestore = FirebaseFirestore.getInstance()
    
    private val _currentLocation = MutableStateFlow<Location?>(null)
    val currentLocation: StateFlow<Location?> = _currentLocation.asStateFlow()
    
    private val _isTracking = MutableStateFlow(false)
    val isTracking: StateFlow<Boolean> = _isTracking.asStateFlow()
    
    companion object {
        @Volatile
        private var INSTANCE: RealtimeLocationManager? = null
        
        fun getInstance(): RealtimeLocationManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: RealtimeLocationManager().also { INSTANCE = it }
            }
        }
    }
    
    fun initialize(context: Context) {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
        setupLocationCallback()
    }
    
    private fun setupLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { location ->
                    _currentLocation.value = location
                    // Update location in Firestore if user is signed in
                    updateLocationInFirestore(location)
                }
            }
        }
    }
    
    fun startLocationTracking(context: Context, userId: String, userType: String) {
        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        
        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            5000L // 5 seconds
        ).apply {
            setMinUpdateIntervalMillis(3000L) // 3 seconds
            setMaxUpdateDelayMillis(10000L) // 10 seconds
        }.build()
        
        fusedLocationClient?.requestLocationUpdates(
            locationRequest,
            locationCallback!!,
            null
        )
        
        _isTracking.value = true
        
        // Save initial location
        fusedLocationClient?.lastLocation?.addOnSuccessListener { location ->
            if (location != null) {
                _currentLocation.value = location
                updateLocationInFirestore(location)
            }
        }
    }
    
    fun stopLocationTracking() {
        locationCallback?.let { callback ->
            fusedLocationClient?.removeLocationUpdates(callback)
        }
        _isTracking.value = false
    }
    
    private fun updateLocationInFirestore(location: Location) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        
        val geoPoint = GeoPoint(location.latitude, location.longitude)
        val locationData = hashMapOf(
            "location" to geoPoint,
            "timestamp" to System.currentTimeMillis(),
            "accuracy" to location.accuracy,
            "speed" to (location.speed * 3.6), // Convert m/s to km/h
            "bearing" to location.bearing
        )
        
        firestore.collection("userLocations").document(userId)
            .set(locationData)
            .addOnFailureListener { exception ->
                println("Failed to update location: ${exception.message}")
            }
    }
    
    fun getLocationForUser(userId: String, onResult: (Location?) -> Unit) {
        firestore.collection("userLocations").document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val geoPoint = document.getGeoPoint("location")
                    val timestamp = document.getLong("timestamp") ?: 0
                    
                    if (geoPoint != null) {
                        val location = Location("firestore")
                        location.latitude = geoPoint.latitude
                        location.longitude = geoPoint.longitude
                        location.time = timestamp
                        onResult(location)
                    } else {
                        onResult(null)
                    }
                } else {
                    onResult(null)
                }
            }
            .addOnFailureListener {
                onResult(null)
            }
    }
    
    fun getNearbyDrivers(
        centerLat: Double,
        centerLng: Double,
        radiusKm: Double,
        onResult: (List<DriverLocation>) -> Unit
    ) {
        // Create a bounding box for the search
        val latRange = radiusKm / 111.0 // Approximate km per degree latitude
        val lngRange = radiusKm / (111.0 * Math.cos(Math.toRadians(centerLat)))
        
        val minLat = centerLat - latRange
        val maxLat = centerLat + latRange
        val minLng = centerLng - lngRange
        val maxLng = centerLng + lngRange
        
        firestore.collection("userLocations")
            .whereGreaterThan("location.latitude", minLat)
            .whereLessThan("location.latitude", maxLat)
            .whereGreaterThan("location.longitude", minLng)
            .whereLessThan("location.longitude", maxLng)
            .get()
            .addOnSuccessListener { documents ->
                val driverLocations = mutableListOf<DriverLocation>()
                
                for (document in documents) {
                    val geoPoint = document.getGeoPoint("location")
                    val timestamp = document.getLong("timestamp") ?: 0
                    val userId = document.id
                    
                    if (geoPoint != null) {
                        val distance = calculateDistance(
                            centerLat, centerLng,
                            geoPoint.latitude, geoPoint.longitude
                        )
                        
                        if (distance <= radiusKm) {
                            driverLocations.add(
                                DriverLocation(
                                    userId = userId,
                                    latitude = geoPoint.latitude,
                                    longitude = geoPoint.longitude,
                                    timestamp = timestamp,
                                    distance = distance
                                )
                            )
                        }
                    }
                }
                
                onResult(driverLocations.sortedBy { it.distance })
            }
            .addOnFailureListener { exception ->
                println("Failed to get nearby drivers: ${exception.message}")
                onResult(emptyList())
            }
    }
    
    fun calculateDistance(
        lat1: Double, lng1: Double,
        lat2: Double, lng2: Double
    ): Double {
        val results = FloatArray(1)
        Location.distanceBetween(lat1, lng1, lat2, lng2, results)
        return results[0] / 1000.0 // Convert to kilometers
    }
    
    fun getDistanceBetween(location1: LatLng, location2: LatLng): Double {
        return calculateDistance(
            location1.latitude, location1.longitude,
            location2.latitude, location2.longitude
        )
    }
}

data class DriverLocation(
    val userId: String,
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long,
    val distance: Double,
    val accuracy: Double = 0.0,
    val speed: Double = 0.0,
    val bearing: Double = 0.0
)
