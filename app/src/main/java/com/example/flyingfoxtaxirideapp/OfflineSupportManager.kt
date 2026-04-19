package com.example.flyingfoxtaxirideapp

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.work.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.TimeUnit

class OfflineSupportManager private constructor() {
    
    private val firestore = FirebaseFirestore.getInstance()
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    
    private val _isOnline = MutableStateFlow(true)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()
    
    private val _pendingOperations = MutableStateFlow<List<PendingOperation>>(emptyList())
    val pendingOperations: StateFlow<List<PendingOperation>> = _pendingOperations.asStateFlow()
    
    companion object {
        @Volatile
        private var INSTANCE: OfflineSupportManager? = null
        
        fun getInstance(): OfflineSupportManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: OfflineSupportManager().also { INSTANCE = it }
            }
        }
    }
    
    fun initialize(context: Context) {
        connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        setupNetworkCallback()
        startSyncWorker(context)
    }
    
    private fun setupNetworkCallback() {
        val networkRequest = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        
        networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                _isOnline.value = true
                syncPendingOperations()
            }
            
            override fun onLost(network: Network) {
                _isOnline.value = false
            }
        }
        
        connectivityManager?.registerNetworkCallback(networkRequest, networkCallback!!)
    }
    
    fun saveOfflineOperation(operation: PendingOperation) {
        val currentOperations = _pendingOperations.value.toMutableList()
        currentOperations.add(operation)
        _pendingOperations.value = currentOperations
        
        // Try to sync immediately if online
        if (_isOnline.value) {
            syncPendingOperations()
        }
    }
    
    fun syncPendingOperations() {
        val operations = _pendingOperations.value
        if (operations.isEmpty()) return
        
        val batch = firestore.batch()
        val operationsToRemove = mutableListOf<PendingOperation>()
        
        for (operation in operations) {
            try {
                when (operation.type) {
                    "create" -> {
                        val docRef = firestore.collection(operation.collection).document(operation.documentId)
                        batch.set(docRef, operation.data)
                    }
                    "update" -> {
                        val docRef = firestore.collection(operation.collection).document(operation.documentId)
                        batch.update(docRef, operation.data)
                    }
                    "delete" -> {
                        val docRef = firestore.collection(operation.collection).document(operation.documentId)
                        batch.delete(docRef)
                    }
                }
                operationsToRemove.add(operation)
            } catch (e: Exception) {
                println("Error preparing operation for sync: ${e.message}")
            }
        }
        
        if (operationsToRemove.isNotEmpty()) {
            batch.commit()
                .addOnSuccessListener {
                    // Remove successfully synced operations
                    val remainingOperations = operations.filter { it !in operationsToRemove }
                    _pendingOperations.value = remainingOperations
                    println("Successfully synced ${operationsToRemove.size} operations")
                }
                .addOnFailureListener { exception ->
                    println("Failed to sync operations: ${exception.message}")
                }
        }
    }
    
    private fun startSyncWorker(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        
        val syncRequest = PeriodicWorkRequestBuilder<SyncWorker>(
            15, TimeUnit.MINUTES,
            5, TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .build()
        
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "sync_offline_operations",
            ExistingPeriodicWorkPolicy.KEEP,
            syncRequest
        )
    }
    
    fun createRideOffline(rideData: Map<String, Any>): String {
        val rideId = System.currentTimeMillis().toString()
        val operation = PendingOperation(
            id = System.currentTimeMillis().toString(),
            type = "create",
            collection = "rides",
            documentId = rideId,
            data = rideData,
            timestamp = System.currentTimeMillis()
        )
        
        saveOfflineOperation(operation)
        return rideId
    }
    
    fun updateRideOffline(rideId: String, updates: Map<String, Any>) {
        val operation = PendingOperation(
            id = System.currentTimeMillis().toString(),
            type = "update",
            collection = "rides",
            documentId = rideId,
            data = updates,
            timestamp = System.currentTimeMillis()
        )
        
        saveOfflineOperation(operation)
    }
    
    fun sendMessageOffline(rideId: String, messageData: Map<String, Any>) {
        val messageId = System.currentTimeMillis().toString()
        val operation = PendingOperation(
            id = System.currentTimeMillis().toString(),
            type = "create",
            collection = "chats/ride_$rideId/messages",
            documentId = messageId,
            data = messageData,
            timestamp = System.currentTimeMillis()
        )
        
        saveOfflineOperation(operation)
    }
    
    fun updateLocationOffline(userId: String, locationData: Map<String, Any>) {
        val operation = PendingOperation(
            id = System.currentTimeMillis().toString(),
            type = "update",
            collection = "userLocations",
            documentId = userId,
            data = locationData,
            timestamp = System.currentTimeMillis()
        )
        
        saveOfflineOperation(operation)
    }
    
    fun getOfflineRides(): List<Map<String, Any>> {
        // In a real app, you'd store this in local database (Room)
        // For now, return empty list
        return emptyList()
    }
    
    fun getOfflineMessages(rideId: String): List<Map<String, Any>> {
        // In a real app, you'd store this in local database (Room)
        // For now, return empty list
        return emptyList()
    }
    
    fun clearPendingOperations() {
        _pendingOperations.value = emptyList()
    }
    
    fun destroy() {
        networkCallback?.let { callback ->
            connectivityManager?.unregisterNetworkCallback(callback)
        }
    }
}

data class PendingOperation(
    val id: String,
    val type: String, // create, update, delete
    val collection: String,
    val documentId: String,
    val data: Map<String, Any>,
    val timestamp: Long
)

class SyncWorker(
    context: Context,
    params: WorkerParameters
) : Worker(context, params) {
    
    override fun doWork(): Result {
        return try {
            val offlineManager = OfflineSupportManager.getInstance()
            offlineManager.syncPendingOperations()
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
