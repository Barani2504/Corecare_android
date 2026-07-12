package com.example.corecare.data.models

import com.google.gson.annotations.SerializedName


/**
 * Generic API Response
 */
data class ApiResponse(
    val status: String,
    val message: String?
)

/**
 * Payload classes for POST requests
 */
data class HeartRatePayload(
    @SerializedName("user_id") val userId: Int,
    val bpm: Int
)

data class BPPayload(
    @SerializedName("user_id") val userId: Int,
    val systolic: Int,
    val diastolic: Int
)

data class WeightPayload(
    @SerializedName("user_id") val userId: Int,
    val weight: Double,
    val height: Double,
    val bmi: Double? = null
)

data class MoodWellnessPayload(
    @SerializedName("user_id") val userId: Int,
    val mood: String,
    val symptoms: List<String>,
    @SerializedName("heart_rate") val heartRate: Int,
    @SerializedName("context_note") val contextNote: String
)

data class UserProfileUpdatePayload(
    @SerializedName("user_id") val userId: Int,
    val name: String,
    val age: Int,
    val sex: String,
    val height: Double,
    val phone: String,
    val email: String,
    @SerializedName("profile_picture") val profilePicture: String
)

/**
 * Heart Rate Response from API
 */
data class HeartRateResponse(
    val status: String,
    val bpm: Int?,
    val timestamp: String?,
    val message: String?
)

/**
 * Heart Rate Entry for history
 */
data class HeartRateEntry(
    val id: Int,
    @SerializedName("user_id")
    val userId: Int,
    val bpm: Int,
    val timestamp: String,
    @SerializedName("recorded_at")
    val recordedAt: String?,
    val category: String?
)

/**
 * Heart Rate History Response
 */
data class HeartRateHistoryResponse(
    val status: String,
    val message: String?,
    @SerializedName("data")
    val data: List<HeartRateEntry>?,
    @SerializedName("records")
    val records: List<HeartRateEntry>? = null // Backward compatibility
)

/**
 * Blood Pressure Data
 */
data class BPData(
    @SerializedName("user_id")
    val userId: Int? = null,
    val bpm: Int? = null,
    val systolic: Int,
    val diastolic: Int,
    val category: String?,
    @SerializedName("recorded_at")
    val recordedAt: String?,
    val timestamp: String? = null
)

/**
 * Blood Pressure Response
 */
data class BloodPressureResponse(
    val status: String,
    val message: String?,
    val data: BPData?
)

/**
 * Blood Pressure History Response
 */
data class BPHistoryResponse(
    val status: String,
    val message: String?,
    val data: List<BPData>?
)

/**
 * Weight Data
 */
data class WeightData(
    @SerializedName("user_id")
    val userId: Int? = null,
    val weight: Double,
    val height: Double,
    val bmi: Double?,
    val category: String?,
    val timestamp: String? = null,
    @SerializedName("recorded_at")
    val recordedAt: String? = null
)

/**
 * Weight Response
 */
data class WeightResponse(
    val status: String,
    val message: String?,
    val data: WeightData?
)

/**
 * Weight History Response
 */
data class WeightHistoryResponse(
    val status: String,
    val message: String?,
    val data: List<WeightData>?
)

/**
 * Mood & Wellness Response
 */
data class MoodWellnessResponse(
    val status: String,
    val mood: String?,
    val symptoms: List<String>?,
    @SerializedName("heart_rate")
    val heartRate: Int?,
    @SerializedName("context_note")
    val contextNote: String?,
    val timestamp: String?,
    val message: String?
)

/**
 * User Profile Data
 */
data class UserProfile(
    @SerializedName("user_id") val userId: Int,
    val name: String,
    val email: String?,
    val phone: String?,
    val age: Int?,
    @SerializedName("sex") val gender: String?,
    val height: Double? = null,
    @SerializedName("profile_picture") val avatar: String?
)

/**
 * User Profile Response
 */
data class UserProfileResponse(
    val status: String,
    val message: String?,
    val data: UserProfile?
)

/**
 * Complete Vitals Response for AI Assistant
 */
data class CompleteVitalsResponse(
    val status: String,
    @SerializedName("stress_percentage") val stressPercentage: Double,
    @SerializedName("stress_category") val stressCategory: String,
    val bpm: Int?,
    val category: String?,
    val systolic: Int?,
    val diastolic: Int?
)

/**
 * Cardiac Risk Assessment Response/Model
 */
data class CardiacRiskAssessment(
    @SerializedName("risk_score") val riskScore: Int,
    @SerializedName("risk_level") val riskLevel: String,
    val factors: List<String>,
    val recommendations: List<String>,
    @SerializedName("avg_bpm") val avgBpm: Double? = null,
    @SerializedName("min_bpm") val minBpm: Int? = null,
    @SerializedName("max_bpm") val maxBpm: Int? = null,
    @SerializedName("hrv_rmssd_ms") val hrv: Double? = null
)

/**
 * Report Summary Data
 */
data class ReportSummary(
    @SerializedName("avg_bpm") val avgBpm: Double = 0.0,
    @SerializedName("min_bpm") val minBpm: Int = 0,
    @SerializedName("max_bpm") val maxBpm: Int = 0,
    @SerializedName("avg_bp_systolic") val avgBpSystolic: Int = 0,
    @SerializedName("avg_bp_diastolic") val avgBpDiastolic: Int = 0,
    @SerializedName("avg_hrv") val avgHrv: Double? = null,
    @SerializedName("resting_heart_rate") val restingHeartRate: Double? = null,
    @SerializedName("recovery_heart_rate") val recoveryHeartRate: Double? = null,
    @SerializedName("measurement_count") val measurementCount: Int = 0
)

/**
 * Daily Reading Record for Reports
 */
data class DailyReadingRecord(
    val date: String = "",
    @SerializedName("avg_bpm") val avgBpm: Double = 0.0,
    @SerializedName("avg_systolic") val avgSystolic: Int = 0,
    @SerializedName("avg_diastolic") val avgDiastolic: Int = 0,
    @SerializedName("measurement_count") val measurementCount: Int = 0,
    val hrv: Double? = null
)

/**
 * Report Response (Daily/Weekly/Monthly)
 */
data class ReportResponse(
    val status: String,
    val message: String? = null,
    // Support all variants of summary keys from various report endpoints
    @SerializedName("weekly_summary") private val _weeklySummary: ReportSummary? = null,
    @SerializedName("daily_summary") private val _dailySummary: ReportSummary? = null,
    @SerializedName("monthly_summary") private val _monthlySummary: ReportSummary? = null,
    @SerializedName("summary") private val _summary: ReportSummary? = null,
    
    @SerializedName("daily_readings") val dailyReadings: List<DailyReadingRecord>? = null
) {
    // Computed property to get the summary regardless of which key the API used
    val summary: ReportSummary?
        get() = _weeklySummary ?: _dailySummary ?: _monthlySummary ?: _summary
}

/**
 * Stress Pattern Enum
 */
enum class StressPattern(val displayName: String, val trend: String) {
    STABLE("Stable", "→"),
    MODERATE("Moderate", "↗"),
    ESCALATING("Escalating", "↑↑"),
    ACUTE("Acute", "⚠"),
    RECOVERY("Recovery", "↘")
}

/**
 * Timeframe Filter for Reports
 */
enum class TimeFrame(val displayName: String) {
    DAILY("Today"),
    WEEKLY("This Week"),
    MONTHLY("This Month")
}
