package com.example.flyingfoxtaxirideapp

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class RealtimeMessagingManager private constructor() {
    
    private val firestore = FirebaseFirestore.getInstance()
    private var messageListener: ListenerRegistration? = null
    
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()
    
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    
    companion object {
        @Volatile
        private var INSTANCE: RealtimeMessagingManager? = null
        
        fun getInstance(): RealtimeMessagingManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: RealtimeMessagingManager().also { INSTANCE = it }
            }
        }
    }
    
    fun startChat(rideId: String) {
        val chatId = "ride_$rideId"
        
        messageListener = firestore.collection("chats").document(chatId)
            .collection("messages")
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    println("Error listening to messages: ${exception.message}")
                    _isConnected.value = false
                    return@addSnapshotListener
                }
                
                if (snapshot != null) {
                    val messages = snapshot.documents.mapNotNull { document ->
                        document.toObject(ChatMessage::class.java)
                    }
                    _messages.value = messages
                    _isConnected.value = true
                }
            }
    }
    
    fun sendMessage(
        rideId: String,
        senderId: String,
        senderName: String,
        message: String,
        messageType: String = "text"
    ) {
        val chatId = "ride_$rideId"
        val messageId = System.currentTimeMillis().toString()
        
        val chatMessage = ChatMessage(
            messageId = messageId,
            rideId = rideId,
            senderId = senderId,
            senderName = senderName,
            message = message,
            messageType = messageType,
            timestamp = System.currentTimeMillis(),
            isRead = false
        )
        
        firestore.collection("chats").document(chatId)
            .collection("messages").document(messageId)
            .set(chatMessage)
            .addOnSuccessListener {
                println("Message sent successfully")
            }
            .addOnFailureListener { exception ->
                println("Failed to send message: ${exception.message}")
            }
    }
    
    fun sendLocationMessage(rideId: String, senderId: String, senderName: String, latitude: Double, longitude: Double) {
        val locationMessage = "My location: https://maps.google.com/?q=$latitude,$longitude"
        sendMessage(rideId, senderId, senderName, locationMessage, "location")
    }
    
    fun sendRideUpdateMessage(rideId: String, updateType: String, additionalInfo: String = "") {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser != null) {
            val senderName = "System"
            val message = when (updateType) {
                "driver_arrived" -> "Driver has arrived at pickup location"
                "ride_started" -> "Ride has started"
                "ride_completed" -> "Ride completed successfully"
                "ride_cancelled" -> "Ride has been cancelled. $additionalInfo"
                "payment_received" -> "Payment received: $additionalInfo"
                else -> "Ride update: $updateType"
            }
            
            sendMessage(rideId, "system", senderName, message, "system")
        }
    }
    
    fun markMessageAsRead(messageId: String) {
        firestore.collection("chats")
            .whereEqualTo("messages.messageId", messageId)
            .get()
            .addOnSuccessListener { documents ->
                for (document in documents) {
                    document.reference.update("messages.$messageId.isRead", true)
                }
            }
    }
    
    fun markAllMessagesAsRead(rideId: String, userId: String) {
        val chatId = "ride_$rideId"
        
        firestore.collection("chats").document(chatId)
            .collection("messages")
            .whereEqualTo("senderId", userId)
            .whereEqualTo("isRead", false)
            .get()
            .addOnSuccessListener { documents ->
                val batch = firestore.batch()
                for (document in documents) {
                    batch.update(document.reference, "isRead", true)
                }
                batch.commit()
            }
    }
    
    fun getUnreadMessageCount(rideId: String, userId: String, onResult: (Int) -> Unit) {
        val chatId = "ride_$rideId"
        
        firestore.collection("chats").document(chatId)
            .collection("messages")
            .whereNotEqualTo("senderId", userId)
            .whereEqualTo("isRead", false)
            .get()
            .addOnSuccessListener { documents ->
                onResult(documents.size())
            }
            .addOnFailureListener {
                onResult(0)
            }
    }
    
    fun stopChat() {
        messageListener?.remove()
        messageListener = null
        _messages.value = emptyList()
        _isConnected.value = false
    }
    
    fun sendTypingIndicator(rideId: String, senderId: String, senderName: String, isTyping: Boolean) {
        val chatId = "ride_$rideId"
        val typingData = mapOf(
            "senderId" to senderId,
            "senderName" to senderName,
            "isTyping" to isTyping,
            "timestamp" to System.currentTimeMillis()
        )
        
        firestore.collection("chats").document(chatId)
            .collection("typing").document(senderId)
            .set(typingData)
    }
    
    fun getTypingUsers(rideId: String, onResult: (List<String>) -> Unit) {
        val chatId = "ride_$rideId"
        val currentTime = System.currentTimeMillis()
        val fiveSecondsAgo = currentTime - 5000 // 5 seconds timeout
        
        firestore.collection("chats").document(chatId)
            .collection("typing")
            .whereGreaterThan("timestamp", fiveSecondsAgo)
            .whereEqualTo("isTyping", true)
            .get()
            .addOnSuccessListener { documents ->
                val typingUsers = documents.mapNotNull { document ->
                    val senderName = document.getString("senderName")
                    val senderId = document.getString("senderId")
                    if (senderId != FirebaseAuth.getInstance().currentUser?.uid) {
                        senderName
                    } else null
                }
                onResult(typingUsers)
            }
            .addOnFailureListener {
                onResult(emptyList())
            }
    }
}

data class ChatMessage(
    val messageId: String = "",
    val rideId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val message: String = "",
    val messageType: String = "text", // text, location, system, image
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)
