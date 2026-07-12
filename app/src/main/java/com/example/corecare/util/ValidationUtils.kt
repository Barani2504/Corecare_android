package com.example.corecare.util

import java.util.regex.Pattern

/**
 * Validation utilities for user input
 * Matches validation logic from iOS LoginView.swift
 */
object ValidationUtils {
    
    private val EMAIL_PATTERN = Pattern.compile(
        "^[A-Z0-9a-z._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    )
    
    private val PHONE_PATTERN = Pattern.compile(
        "^\\+?[0-9 ]{7,15}$"
    )
    
    private val PASSWORD_PATTERN = Pattern.compile(
        "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^\\da-zA-Z]).{8,}$"
    )
    
    /**
     * Validate email format
     */
    fun isValidEmail(email: String): Boolean {
        return EMAIL_PATTERN.matcher(email).matches()
    }
    
    /**
     * Validate phone number format
     */
    fun isValidPhone(phone: String): Boolean {
        return PHONE_PATTERN.matcher(phone).matches()
    }
    
    /**
     * Validate password requirements:
     * - Minimum 8 characters
     * - At least one uppercase letter
     * - At least one lowercase letter
     * - At least one digit
     * - At least one special character
     */
    fun isValidPassword(password: String): Boolean {
        return PASSWORD_PATTERN.matcher(password).matches()
    }
    
    /**
     * Validate email or phone number
     */
    fun isValidEmailOrPhone(input: String): Boolean {
        return isValidEmail(input) || isValidPhone(input)
    }
    
    /**
     * Calculate BMI from weight (kg) and height (cm)
     */
    fun calculateBMI(weight: Double, height: Double): Double {
        if (height <= 0) return 0.0
        val heightInMeters = height / 100.0
        return weight / (heightInMeters * heightInMeters)
    }
    
    /**
     * Get BMI category
     */
    fun getBMICategory(bmi: Double): String {
        return when {
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Normal"
            bmi < 30.0 -> "Overweight"
            else -> "Obese"
        }
    }
    
    /**
     * Get blood pressure category
     */
    fun getBPCategory(systolic: Int, diastolic: Int): String {
        return when {
            systolic < 120 && diastolic < 80 -> "Normal"
            systolic < 130 && diastolic < 80 -> "Elevated"
            systolic < 140 || diastolic < 90 -> "Hypertension Stage 1"
            systolic >= 140 || diastolic >= 90 -> "Hypertension Stage 2"
            systolic >= 180 || diastolic >= 120 -> "Hypertensive Crisis"
            else -> "Unknown"
        }
    }
    
    /**
     * Get heart rate category
     */
    fun getHeartRateCategory(bpm: Int): String {
        return when {
            bpm < 60 -> "Low (Bradycardia)"
            bpm <= 100 -> "Normal"
            bpm <= 120 -> "Elevated"
            else -> "High (Tachycardia)"
        }
    }
}
