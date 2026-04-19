package com.example.flyingfoxtaxirideapp

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class MyFirebaseMessagingService : FirebaseMessagingService() {
    
    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        
        // Handle data payload
        remoteMessage.data.isNotEmpty().let {
            val rideId = remoteMessage.data["rideId"]
            val type = remoteMessage.data["type"]
            val title = remoteMessage.data["title"] ?: "Taxi App"
            val body = remoteMessage.data["body"] ?: "You have a new notification"
            
            when (type) {
                "ride_request" -> handleRideRequestNotification(rideId, title, body)
                "ride_accepted" -> handleRideAcceptedNotification(rideId, title, body)
                "ride_started" -> handleRideStartedNotification(rideId, title, body)
                "ride_completed" -> handleRideCompletedNotification(rideId, title, body)
                "driver_location" -> handleDriverLocationNotification(rideId, title, body)
                "ride_cancelled" -> handleRideCancelledNotification(rideId, title, body)
                else -> showNotification(title, body)
            }
        }
        
        // Handle notification payload
        remoteMessage.notification?.let { notification ->
            showNotification(
                notification.title ?: "Taxi App",
                notification.body ?: "You have a new notification"
            )
        }
    }
    
    private fun handleRideRequestNotification(rideId: String?, title: String, body: String) {
        val intent = Intent(this, DriverRideRequestsActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("rideId", rideId)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        showNotificationWithIntent(title, body, pendingIntent, "RIDE_REQUESTS")
    }
    
    private fun handleRideAcceptedNotification(rideId: String?, title: String, body: String) {
        val intent = Intent(this, UserDashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("rideId", rideId)
            putExtra("showRideTracking", true)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this, 1, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        showNotificationWithIntent(title, body, pendingIntent, "RIDE_ACCEPTED")
    }
    
    private fun handleRideStartedNotification(rideId: String?, title: String, body: String) {
        val intent = Intent(this, UserDashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("rideId", rideId)
            putExtra("showRideTracking", true)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this, 2, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        showNotificationWithIntent(title, body, pendingIntent, "RIDE_STARTED")
    }
    
    private fun handleRideCompletedNotification(rideId: String?, title: String, body: String) {
        val intent = Intent(this, UserDashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("rideId", rideId)
            putExtra("showRideCompleted", true)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this, 3, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        showNotificationWithIntent(title, body, pendingIntent, "RIDE_COMPLETED")
    }
    
    private fun handleDriverLocationNotification(rideId: String?, title: String, body: String) {
        // This is for real-time location updates - no specific action needed
        showNotification(title, body)
    }
    
    private fun handleRideCancelledNotification(rideId: String?, title: String, body: String) {
        val intent = Intent(this, UserDashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("rideId", rideId)
            putExtra("showRideCancelled", true)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this, 4, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        showNotificationWithIntent(title, body, pendingIntent, "RIDE_CANCELLED")
    }
    
    private fun showNotification(title: String, body: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        showNotificationWithIntent(title, body, pendingIntent, "GENERAL")
    }
    
    private fun showNotificationWithIntent(
        title: String,
        body: String,
        pendingIntent: PendingIntent,
        channelId: String
    ) {
        val channelId = "taxi_app_$channelId"
        val notificationId = System.currentTimeMillis().toInt()
        
        val notificationBuilder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notification) // You'll need to add this icon
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
        
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        // Create notification channel for Android O and above
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Taxi App Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for taxi app"
                enableLights(true)
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }
        
        notificationManager.notify(notificationId, notificationBuilder.build())
    }
    
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        
        // Send token to server
        sendTokenToServer(token)
    }
    
    private fun sendTokenToServer(token: String) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId != null) {
            FirebaseFirestore.getInstance().collection("users").document(userId)
                .update("fcmToken", token)
                .addOnSuccessListener {
                    println("FCM token updated successfully")
                }
                .addOnFailureListener { exception ->
                    println("Failed to update FCM token: ${exception.message}")
                }
        }
    }
}
