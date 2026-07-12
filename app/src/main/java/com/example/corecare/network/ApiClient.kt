package com.example.corecare.network

import com.example.corecare.data.models.*
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import com.google.gson.GsonBuilder
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

/**
 * Retrofit API interface for Core Care backend
 */
interface ApiService {
    
    @POST("login.php")
    suspend fun login(@Body request: Map<String, String>): LoginResponse
    
    @POST("register.php")
    suspend fun register(@Body request: RegisterRequest): RegisterResponse
    
    @POST("forgot.php")
    suspend fun forgotPassword(@Body request: Map<String, String>): ApiResponse
    
    @GET("user.php")
    suspend fun getUserDetails(@Query("user_id") userId: Int): UserProfileResponse
    
    @POST("user.php")
    suspend fun updateUserProfile(@Body request: UserProfileUpdatePayload): ApiResponse
    
    @GET("heartbeat.php")
    suspend fun getLatestHeartRate(
        @Query("user_id") userId: Int,
        @Query("type") type: String = "latest"
    ): HeartRateResponse
    
    @GET("heartbeat.php")
    suspend fun getHeartRateHistory(
        @Query("user_id") userId: Int,
        @Query("type") type: String = "history"
    ): HeartRateHistoryResponse
    
    @POST("heartbeat.php")
    suspend fun storeHeartRate(@Body request: HeartRatePayload): ApiResponse
    
    @GET("bp.php")
    suspend fun getLatestBloodPressure(
        @Query("user_id") userId: Int,
        @Query("type") type: String = "latest"
    ): BloodPressureResponse
    
    @POST("bp.php")
    suspend fun storeBloodPressure(@Body request: BPPayload): ApiResponse
    
    @GET("weight.php")
    suspend fun getLatestWeight(
        @Query("user_id") userId: Int,
        @Query("type") type: String = "latest"
    ): WeightResponse
    
    @POST("weight.php")
    suspend fun storeWeight(@Body request: WeightPayload): ApiResponse
    
    @GET("mood_wellness.php")
    suspend fun getLatestMood(
        @Query("user_id") userId: Int,
        @Query("type") type: String = "latest"
    ): MoodWellnessResponse
    
    @POST("mood_wellness.php")
    suspend fun storeMoodWellness(@Body request: MoodWellnessPayload): ApiResponse
    
    @GET("stress.php")
    suspend fun getStressLevel(@Query("user_id") userId: Int): CompleteVitalsResponse
    
    @GET("risk_assessment.php")
    suspend fun getRiskAssessment(@Query("user_id") userId: Int): CardiacRiskAssessment
    
    @GET("daily_report.php")
    suspend fun getDailyReport(@Query("user_id") userId: Int): ReportResponse
    
    @GET("weekly_report.php")
    suspend fun getWeeklyReport(@Query("user_id") userId: Int): ReportResponse
    
    @GET("monthly_report.php")
    suspend fun getMonthlyReport(@Query("user_id") userId: Int): ReportResponse
    
    @DELETE("delete_account.php")
    suspend fun deleteAccount(@Query("user_id") userId: Int): ApiResponse
}

/**
 * API Client singleton for network requests
 */
object ApiClient {
    private const val BASE_URL = "http://14.139.187.229:8081/oct/spic_730/corecare/"
    
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }
    
    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()
    
    private val gson = GsonBuilder()
        .setLenient()
        .create()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
    
    val apiService: ApiService = retrofit.create(ApiService::class.java)
    
    /**
     * Helper method to get complete stress data for AI Assistant
     */
    suspend fun getStressData(userId: Int): CompleteVitalsResponse {
        return apiService.getStressLevel(userId)
    }
}
