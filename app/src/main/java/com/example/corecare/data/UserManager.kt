package com.example.corecare.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.corecare.data.models.LoginData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

/**
 * User Manager - Singleton for managing user session
 * Equivalent to UserManager class in iOS (LoginView.swift)
 */
class UserManager private constructor(private val context: Context) {
    
    companion object {
        @Volatile
        private var INSTANCE: UserManager? = null
        
        private val USER_ID = intPreferencesKey("user_id")
        private val NAME = stringPreferencesKey("name")
        private val EMAIL_OR_PHONE = stringPreferencesKey("email_or_phone")
        private val AVATAR = stringPreferencesKey("avatar")
        private val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        
        fun getInstance(context: Context): UserManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: UserManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
    
    /**
     * Flow for observing login state
     */
    val isLoggedInFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[IS_LOGGED_IN] ?: false
    }
    
    /**
     * Flow for observing user ID
     */
    val userIdFlow: Flow<Int?> = context.dataStore.data.map { preferences ->
        val userId = preferences[USER_ID] ?: 0
        if (userId > 0) userId else null
    }
    
    /**
     * Flow for observing user avatar
     */
    val avatarFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[AVATAR] ?: ""
    }

    /**
     * Flow for observing user session data
     */
    val userDataFlow: Flow<LoginData?> = context.dataStore.data.map { preferences ->
        val userId = preferences[USER_ID] ?: 0
        val name = preferences[NAME] ?: "User"
        val emailOrPhone = preferences[EMAIL_OR_PHONE] ?: ""
        val isLoggedIn = preferences[IS_LOGGED_IN] ?: false

        if (isLoggedIn && userId > 0) {
            LoginData(userId, name, emailOrPhone)
        } else {
            null
        }
    }
    
    /**
     * Get current user ID synchronously
     */
    suspend fun getCurrentUserId(): Int? {
        val userId = context.dataStore.data.first()[USER_ID] ?: 0
        return if (userId > 0) userId else null
    }
    
    /**
     * Get current user data synchronously
     */
    suspend fun getCurrentUserData(): LoginData? {
        val prefs = context.dataStore.data.first()
        val userId = prefs[USER_ID] ?: 0
        val name = prefs[NAME] ?: "User"
        val emailOrPhone = prefs[EMAIL_OR_PHONE] ?: ""
        val isLoggedIn = prefs[IS_LOGGED_IN] ?: false
        
        return if (isLoggedIn && userId > 0) {
            LoginData(userId, name, emailOrPhone)
        } else {
            null
        }
    }
    
    /**
     * Check if user is currently logged in
     */
    suspend fun isLoggedIn(): Boolean {
        return context.dataStore.data.first()[IS_LOGGED_IN] ?: false
    }
    
    /**
     * Save user data after successful login
     */
    suspend fun setUserData(loginData: LoginData, avatar: String = "") {
        context.dataStore.edit { preferences ->
            preferences[USER_ID] = loginData.userId
            preferences[NAME] = loginData.name
            preferences[EMAIL_OR_PHONE] = loginData.emailOrPhone
            preferences[AVATAR] = avatar
            preferences[IS_LOGGED_IN] = true
        }
        println("UserManager: Set user data - ID: ${loginData.userId}, Email: ${loginData.emailOrPhone}, Avatar: $avatar")
    }
    
    /**
     * Update user avatar separately
     */
    suspend fun updateAvatar(avatar: String) {
        context.dataStore.edit { preferences ->
            preferences[AVATAR] = avatar
        }
        println("UserManager: Updated avatar to: $avatar")
    }
    
    /**
     * Get current user avatar
     */
    suspend fun getUserAvatar(): String {
        return context.dataStore.data.first()[AVATAR] ?: ""
    }
    
    /**
     * Clear user data and logout
     */
    suspend fun logout() {
        context.dataStore.edit { preferences ->
            preferences.clear()
        }
        println("UserManager: User logged out")
    }
    
    /**
     * Validate current session
     */
    suspend fun validateSession(): Boolean {
        val prefs = context.dataStore.data.first()
        val userId = prefs[USER_ID] ?: 0
        val isLoggedIn = prefs[IS_LOGGED_IN] ?: false
        
        val isValid = isLoggedIn && userId > 0
        
        println("UserManager: Validating session...")
        println("- isLoggedIn: $isLoggedIn")
        println("- userId: $userId")
        println("- isValid: $isValid")
        
        return isValid
    }
    
    /**
     * Print current state for debugging
     */
    suspend fun printCurrentState() {
        val prefs = context.dataStore.data.first()
        val userId = prefs[USER_ID] ?: 0
        val emailOrPhone = prefs[EMAIL_OR_PHONE] ?: "nil"
        val isLoggedIn = prefs[IS_LOGGED_IN] ?: false
        
        println("=== UserManager Current State ===")
        println("isLoggedIn: $isLoggedIn")
        println("userId: $userId")
        println("emailOrPhone: $emailOrPhone")
        println("================================")
    }
}
