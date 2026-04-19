package com.example.flyingfoxtaxirideapp

import android.content.Context
import android.location.Location
import com.google.android.gms.maps.model.LatLng

object FareCalculator {
    
    // Base fare and rates
    private const val BASE_FARE = 2.50
    private const val RATE_PER_KM = 1.20
    private const val RATE_PER_MINUTE = 0.30
    private const val MINIMUM_FARE = 5.00
    
    // Calculate distance between two points using Haversine formula
    fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadius = 6371.0 // Earth's radius in kilometers
        
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2)
        
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        
        return earthRadius * c
    }
    
    // Calculate fare based on distance and estimated time
    fun calculateFare(distanceKm: Double, estimatedTimeMinutes: Int): Double {
        val distanceFare = distanceKm * RATE_PER_KM
        val timeFare = estimatedTimeMinutes * RATE_PER_MINUTE
        val totalFare = BASE_FARE + distanceFare + timeFare
        
        return Math.max(totalFare, MINIMUM_FARE)
    }
    
    // Calculate estimated time based on distance (simplified)
    fun calculateEstimatedTime(distanceKm: Double): Int {
        // Assume average speed of 30 km/h in city traffic
        val averageSpeedKmh = 30.0
        val timeHours = distanceKm / averageSpeedKmh
        return (timeHours * 60).toInt() // Convert to minutes
    }
    
    // Get fare breakdown
    fun getFareBreakdown(distanceKm: Double, estimatedTimeMinutes: Int): FareBreakdown {
        val distanceFare = distanceKm * RATE_PER_KM
        val timeFare = estimatedTimeMinutes * RATE_PER_MINUTE
        val subtotal = BASE_FARE + distanceFare + timeFare
        val totalFare = Math.max(subtotal, MINIMUM_FARE)
        
        return FareBreakdown(
            baseFare = BASE_FARE,
            distanceFare = distanceFare,
            timeFare = timeFare,
            subtotal = subtotal,
            totalFare = totalFare,
            distanceKm = distanceKm,
            estimatedTimeMinutes = estimatedTimeMinutes
        )
    }
}

data class FareBreakdown(
    val baseFare: Double,
    val distanceFare: Double,
    val timeFare: Double,
    val subtotal: Double,
    val totalFare: Double,
    val distanceKm: Double,
    val estimatedTimeMinutes: Int
)
