package com.example.flyingfoxtaxirideapp

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class RealtimeAuthManager private constructor() {
    
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private var sharedPreferences: SharedPreferences? = null
    
    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()
    
    private val _userProfile = MutableStateFlow<UserProfile?>(null)
    val userProfile: StateFlow<UserProfile?> = _userProfile.asStateFlow()
    
    companion object {
        @Volatile
        private var INSTANCE: RealtimeAuthManager? = null
        
        fun getInstance(): RealtimeAuthManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: RealtimeAuthManager().also { INSTANCE = it }
            }
        }
    }
    
    fun initialize(context: Context) {
        sharedPreferences = context.getSharedPreferences("taxi_app_prefs", Context.MODE_PRIVATE)
        setupAuthStateListener()
    }
    
    private fun setupAuthStateListener() {
        auth.addAuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (user != null) {
                // User is signed in, fetch their profile
                fetchUserProfile(user)
            } else {
                // User is signed out
                _authState.value = AuthState.SignedOut
                _userProfile.value = null
            }
        }
    }
    
    private fun fetchUserProfile(user: FirebaseUser) {
        firestore.collection("users").document(user.uid)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val userType = document.getString("userType") ?: "user"
                    val email = document.getString("email") ?: user.email ?: ""
                    val name = document.getString("name") ?: ""
                    val phone = document.getString("phone") ?: ""
                    val profileImage = document.getString("profileImage") ?: ""
                    val isOnline = document.getBoolean("isOnline") ?: false
                    val lastSeen = document.getLong("lastSeen") ?: System.currentTimeMillis()
                    
                    val profile = UserProfile(
                        uid = user.uid,
                        email = email,
                        name = name,
                        phone = phone,
                        userType = userType,
                        profileImage = profileImage,
                        isOnline = isOnline,
                        lastSeen = lastSeen
                    )
                    
                    _userProfile.value = profile
                    _authState.value = AuthState.SignedIn(profile)
                    
                    // Update online status
                    updateOnlineStatus(true)
                } else {
                    _authState.value = AuthState.SignedOut
                }
            }
            .addOnFailureListener {
                _authState.value = AuthState.Error("Failed to fetch user profile")
            }
    }
    
    fun signIn(email: String, password: String, onResult: (AuthResult) -> Unit) {
        _authState.value = AuthState.Loading
        
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    // Auth state listener will handle the rest
                    onResult(AuthResult.Success)
                } else {
                    _authState.value = AuthState.Error(task.exception?.message ?: "Sign in failed")
                    onResult(AuthResult.Error(task.exception?.message ?: "Sign in failed"))
                }
            }
    }
    
    fun signUp(email: String, password: String, userType: String, name: String, phone: String, onResult: (AuthResult) -> Unit) {
        _authState.value = AuthState.Loading
        
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    if (user != null) {
                        // Save user profile to Firestore
                        val userData = hashMapOf(
                            "userType" to userType,
                            "email" to email,
                            "name" to name,
                            "phone" to phone,
                            "isOnline" to true,
                            "lastSeen" to System.currentTimeMillis(),
                            "createdAt" to System.currentTimeMillis()
                        )
                        
                        firestore.collection("users").document(user.uid)
                            .set(userData)
                            .addOnSuccessListener {
                                onResult(AuthResult.Success)
                            }
                            .addOnFailureListener { exception ->
                                onResult(AuthResult.Error(exception.message ?: "Failed to save user data"))
                            }
                    } else {
                        onResult(AuthResult.Error("User creation failed"))
                    }
                } else {
                    _authState.value = AuthState.Error(task.exception?.message ?: "Sign up failed")
                    onResult(AuthResult.Error(task.exception?.message ?: "Sign up failed"))
                }
            }
    }
    
    fun signOut() {
        updateOnlineStatus(false)
        auth.signOut()
    }
    
    fun updateOnlineStatus(isOnline: Boolean) {
        val user = auth.currentUser
        if (user != null) {
            val updates = hashMapOf<String, Any>(
                "isOnline" to isOnline,
                "lastSeen" to System.currentTimeMillis()
            )
            
            firestore.collection("users").document(user.uid)
                .update(updates)
                .addOnFailureListener { exception ->
                    println("Failed to update online status: ${exception.message}")
                }
        }
    }
    
    fun updateUserProfile(updates: Map<String, Any>, onResult: (Boolean, String?) -> Unit) {
        val user = auth.currentUser
        if (user != null) {
            firestore.collection("users").document(user.uid)
                .update(updates)
                .addOnSuccessListener {
                    onResult(true, null)
                    // Refresh user profile
                    fetchUserProfile(user)
                }
                .addOnFailureListener { exception ->
                    onResult(false, exception.message)
                }
        } else {
            onResult(false, "User not authenticated")
        }
    }
    
    fun getCurrentUser(): FirebaseUser? = auth.currentUser
    
    fun isUserSignedIn(): Boolean = auth.currentUser != null
}

sealed class AuthState {
    object Loading : AuthState()
    data class SignedIn(val userProfile: UserProfile) : AuthState()
    object SignedOut : AuthState()
    data class Error(val message: String) : AuthState()
}

sealed class AuthResult {
    object Success : AuthResult()
    data class Error(val message: String) : AuthResult()
}

data class UserProfile(
    val uid: String,
    val email: String,
    val name: String,
    val phone: String,
    val userType: String,
    val profileImage: String = "",
    val isOnline: Boolean = false,
    val lastSeen: Long = System.currentTimeMillis()
)
