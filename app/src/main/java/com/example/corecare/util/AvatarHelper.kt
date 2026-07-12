package com.example.corecare.util

import android.content.Context

/**
 * Helper object for avatar-related functionality
 * Provides shared utilities for avatar display across the app
 */
object AvatarHelper {
    
    /**
     * Get drawable resource ID from avatar name
     * @param context Android context
     * @param avatarName Name of the avatar (e.g., "avatar1", "avatar2")
     * @return Drawable resource ID, or 0 if not found
     */
    fun getAvatarDrawable(context: Context, avatarName: String?): Int {
        if (avatarName.isNullOrBlank()) return 0
        return context.resources.getIdentifier(avatarName, "drawable", context.packageName)
    }
    
    /**
     * Get list of all available avatar names
     * @return List of avatar names (avatar1 to avatar12)
     */
    fun getAvailableAvatars(): List<String> {
        return (1..12).map { "avatar$it" }
    }
}
