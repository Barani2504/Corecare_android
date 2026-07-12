package com.example.corecare.ui.screens.ai

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.corecare.data.UserManager
import com.example.corecare.data.models.*
import com.example.corecare.network.ApiClient
import android.util.Log
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// Data models moved to HealthModels.kt

enum class RecommendationPriority {
    CRITICAL, HIGH, MEDIUM, LOW
}

data class AdvancedRecommendation(
    val icon: String,
    val title: String,
    val description: String,
    val priority: RecommendationPriority,
    val aiConfidence: Double,
    val actionType: String
)

@Composable
fun AIAssistantScreen(
    onNavigateToBreathe: () -> Unit,
    onNavigateToHome: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    
    // State variables
    var heartbeat by remember { mutableStateOf<Int?>(null) }
    var systolic by remember { mutableStateOf<Int?>(null) }
    var diastolic by remember { mutableStateOf<Int?>(null) }
    var stressPercentage by remember { mutableStateOf(0.0) }
    var stressCategory by remember { mutableStateOf("Low") }
    var healthScore by remember { mutableStateOf(85) }
    var cardiacStress by remember { mutableStateOf(0.0) }
    var autonomicBalance by remember { mutableStateOf(0.5) }
    var recoveryTime by remember { mutableStateOf(0) }
    var stressPattern by remember { mutableStateOf(StressPattern.STABLE) }
    var riskFactors by remember { mutableStateOf<List<String>>(emptyList()) }
    
    // Animation states
    var pulseAnimation by remember { mutableStateOf(false) }
    var glowEffect by remember { mutableStateOf(false) }
    var breathingAnimation by remember { mutableStateOf(false) }
    var particleAnimation by remember { mutableStateOf(false) }
    
    // Critical stress alert
    var showCriticalStressAlert by remember { mutableStateOf(false) }
    var criticalAlertShown by remember { mutableStateOf(false) }
    
    // Using static data flag
    var isUsingStaticData by remember { mutableStateOf(false) }
    
    // Get current user ID
    val userManager = UserManager.getInstance(context)
    val currentUserId by userManager.userIdFlow.collectAsState(initial = 0)
    
    // Animation values
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )
    
    // Functions
    fun performAdvancedStressAnalysis() {
        // Calculate cardiac stress
        var stress = 0.0
        heartbeat?.let { bpm ->
            stress += when {
                bpm < 60 -> 0.2
                bpm in 100..119 -> 0.4
                bpm >= 120 -> 0.8
                else -> 0.0
            }
        }
        
        if (systolic != null && diastolic != null) {
            val meanAP = (systolic!! + 2 * diastolic!!) / 3
            if (meanAP >= 90) {
                stress += (meanAP - 90) / 100.0
            }
        }
        
        stress += (stressPercentage / 100) * 0.6
        cardiacStress = min(stress, 1.0)
        
        // Calculate autonomic balance
        var balance = 0.5
        heartbeat?.let { bpm ->
            balance = when (bpm) {
                in 60..80 -> 0.8
                in 81..100 -> 0.6
                in 101..120 -> 0.4
                else -> 0.2
            }
        }
        val stressImpact = 1.0 - (stressPercentage / 100)
        autonomicBalance = (balance + stressImpact) / 2
        
        // Determine stress pattern
        stressPattern = when {
            stressPercentage > 80 -> StressPattern.ACUTE
            stressPercentage > 60 && cardiacStress > 0.6 -> StressPattern.ESCALATING
            stressPercentage > 40 -> StressPattern.MODERATE
            stressPercentage < 20 -> StressPattern.RECOVERY
            else -> StressPattern.STABLE
        }
        
        // Calculate recovery time
        val baseRecovery = (stressPercentage / 10).toInt() * 2
        var modifiers = 0
        if (heartbeat != null && heartbeat!! > 100) modifiers += 3
        if (cardiacStress > 0.6) modifiers += 5
        if (autonomicBalance < 0.4) modifiers += 4
        recoveryTime = maxOf(baseRecovery + modifiers, 2)
        
        // Update health score
        var deductions = 0
        deductions += (stressPercentage * 0.3).toInt()
        deductions += (cardiacStress * 25).toInt()
        deductions += ((1.0 - autonomicBalance) * 20).toInt()
        
        heartbeat?.let { bpm ->
            deductions += when {
                bpm < 60 || bpm >= 120 -> 15
                bpm in 100..119 -> 8
                else -> 0
            }
        }
        
        systolic?.let { sys ->
            deductions += when {
                sys >= 140 -> 20
                sys in 130..139 -> 10
                else -> 0
            }
        }
        
        healthScore = maxOf(100 - deductions, 10)
        
        // Update risk factors
        val newRiskFactors = mutableListOf<String>()
        if (stressPercentage > 70) {
            newRiskFactors.add("Chronic stress detected - elevated cortisol likely")
        }
        if (heartbeat != null && heartbeat!! > 100) {
            newRiskFactors.add("Tachycardia present - sympathetic overdrive ($heartbeat BPM)")
        }
        if (systolic != null && systolic!! > 140) {
            newRiskFactors.add("Hypertensive state - vascular stress ($systolic mmHg)")
        }
        if (cardiacStress > 0.6) {
            newRiskFactors.add("High cardiac workload - myocardial strain detected")
        }
        if (autonomicBalance < 0.4) {
            newRiskFactors.add("Autonomic dysfunction - poor stress adaptation")
        }
        if (recoveryTime > 15) {
            newRiskFactors.add("Prolonged recovery time - reduced resilience")
        }
        riskFactors = newRiskFactors
    }
    
    fun checkForHighStress() {
        val newCategory = when {
            stressPercentage < 40 -> "Low"
            stressPercentage < 60 -> "Moderate"
            else -> "High"
        }
        
        if (newCategory == "High" && !criticalAlertShown && !showCriticalStressAlert) {
            criticalAlertShown = true
            showCriticalStressAlert = true
        }
        stressCategory = newCategory
    }
    
    fun generateAdvancedStaticVitals() {
        heartbeat = (70..85).random()
        systolic = (115..125).random()
        diastolic = (75..85).random()
        stressPercentage = (20..40).random().toDouble()
        stressCategory = "Low"
        stressPattern = StressPattern.STABLE
        healthScore = (80..95).random()
        cardiacStress = 0.2 + (Random.nextDouble() * 0.1)
        autonomicBalance = 0.6 + (Random.nextDouble() * 0.2)
        recoveryTime = (5..15).random()
        
        riskFactors = listOf(
            "Optimal cardiovascular response",
            "Stable autonomic nervous system",
            "Synchronized neural patterns"
        )
        
        performAdvancedStressAnalysis()
        checkForHighStress()
    }
    
    fun fetchAllVitals() {
        val userId = currentUserId ?: 0
        if (userId <= 0) {
            // Only use static data if we are sure there's no user or it's taking too long
            return
        }
        
        scope.launch {
            try {
                // Also fetch latest HR and BP specifically to ensure we have the absolute latest
                // stress.php does this internally, but it's good to be robust
                val response = ApiClient.getStressData(userId)
                
                if (response.status == "success") {
                    heartbeat = response.bpm
                    systolic = response.systolic
                    diastolic = response.diastolic
                    stressPercentage = response.stressPercentage
                    stressCategory = response.stressCategory
                    isUsingStaticData = false
                    
                    performAdvancedStressAnalysis()
                    checkForHighStress()
                } else {
                    // Fallback to static if server error
                    isUsingStaticData = true
                    generateAdvancedStaticVitals()
                }
            } catch (e: Exception) {
                Log.e("AIAssistantScreen", "Error fetching vitals", e)
                // Fallback to static data
                isUsingStaticData = true
                generateAdvancedStaticVitals()
            }
        }
    }
    
    // Start animations and data fetching
    // Unified effect to handle data loading and animations
    LaunchedEffect(currentUserId) {
        // Initial delay for smooth entry
        delay(100)
        
        if (currentUserId != null && currentUserId!! > 0) {
            fetchAllVitals()
        } else if (currentUserId != null) {
            // User ID is available but 0 (might be demo or not fully loaded)
            isUsingStaticData = true
            generateAdvancedStaticVitals()
        }
        
        // Start animations
        delay(300)
        pulseAnimation = true
        glowEffect = true
        particleAnimation = true
        
        // Auto-refresh every 5 seconds
        while (true) {
            delay(5000)
            if (isUsingStaticData) {
                generateAdvancedStaticVitals()
            } else {
                fetchAllVitals()
            }
        }
    }
    
    val coreCareColors = com.example.corecare.ui.theme.LocalCoreCareColors.current
    val colorScheme = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (coreCareColors.isDark) {
                        listOf(Color(0xFF0D1117), Color(0xFF161B22), Color(0xFF0D1117))
                    } else {
                        listOf(Color(0xFFF8F9FA), Color(0xFFEFF2F8), Color(0xFFE9ECEF))
                    }
                )
            )
    ) {
        // Particle background
        ParticleBackground(
            modifier = Modifier.fillMaxSize(),
            particleAnimation = particleAnimation
        )
        
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(scrollState)
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            
            // Header
            AIAssistantHeader(
                onNavigateToHome = onNavigateToHome,
                isUsingStaticData = isUsingStaticData
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Health Score Card
            HealthScoreCard(
                healthScore = healthScore,
                pulseScale = pulseScale,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // Stress Analysis Card
            StressAnalysisCard(
                stressPercentage = stressPercentage,
                stressCategory = stressCategory,
                stressPattern = stressPattern,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // Live Vital Monitoring
            LiveVitalMonitoring(
                heartbeat = heartbeat,
                systolic = systolic,
                diastolic = diastolic,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // Risk Assessment Cards
            RiskAssessmentSection(
                cardiacStress = cardiacStress,
                autonomicBalance = autonomicBalance,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // AI Insights
            AIInsightsCard(
                stressPercentage = stressPercentage,
                cardiacStress = cardiacStress,
                stressPattern = stressPattern,
                healthScore = healthScore,
                autonomicBalance = autonomicBalance,
                recoveryTime = recoveryTime,
                pulseAnimation = pulseAnimation,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // Risk Factors
            if (riskFactors.isNotEmpty()) {
                RiskFactorsSection(
                    riskFactors = riskFactors,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
                Spacer(modifier = Modifier.height(20.dp))
            }
            
            // Recommendations
            RecommendationsSection(
                stressPercentage = stressPercentage,
                cardiacStress = cardiacStress,
                autonomicBalance = autonomicBalance,
                stressPattern = stressPattern,
                recoveryTime = recoveryTime,
                heartbeat = heartbeat,
                healthScore = healthScore,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // Action Buttons
            ActionButtonsSection(
                stressCategory = stressCategory,
                onNavigateToBreathe = onNavigateToBreathe,
                onNavigateToHome = onNavigateToHome,
                glowEffect = glowEffect,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            
            Spacer(modifier = Modifier.height(40.dp))
        }
        
        // Critical Stress Alert
        if (showCriticalStressAlert) {
            CriticalStressAlert(
                stressPercentage = stressPercentage,
                onDismiss = { showCriticalStressAlert = false },
                onStartBreathe = {
                    showCriticalStressAlert = false
                    onNavigateToBreathe()
                }
            )
        }
    }
}

@Composable
fun AIAssistantHeader(
    onNavigateToHome: () -> Unit,
    isUsingStaticData: Boolean,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val coreCareColors = com.example.corecare.ui.theme.LocalCoreCareColors.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onNavigateToHome,
            modifier = Modifier
                .size(48.dp)
                .shadow(4.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(coreCareColors.cardBackground)
        ) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "Back",
                tint = colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }
        
        Spacer(modifier = Modifier.weight(1f))
        
        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF9C27B0).copy(alpha = 0.2f),
                                    Color(0xFF9C27B0).copy(alpha = 0.05f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = null,
                        tint = Color(0xFF9C27B0),
                        modifier = Modifier.size(28.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(14.dp))
                
                Column {
                    Text(
                        text = "Core AI",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = colorScheme.onBackground
                    )
                    Text(
                        text = "Health Diagnostics",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
            
            if (isUsingStaticData) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFFC107).copy(alpha = 0.2f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        Color(0xFFFFC107).copy(alpha = 0.5f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Color(0xFFFFC107),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Demo Mode",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFFFC107)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HealthScoreCard(
    healthScore: Int,
    pulseScale: Float,
    modifier: Modifier = Modifier
) {
    val healthScoreColor = when {
        healthScore >= 95 -> Color(0xFF4CAF50)
        healthScore >= 85 -> Color(0xFF00BCD4)
        healthScore >= 70 -> Color(0xFF2196F3)
        healthScore >= 55 -> Color(0xFFFF9800)
        healthScore >= 40 -> Color(0xFFF44336).copy(alpha = 0.8f)
        else -> Color(0xFFF44336)
    }
    
    val healthScoreDescription = when {
        healthScore >= 95 -> "Peak Performance"
        healthScore >= 85 -> "Excellent Health"
        healthScore >= 70 -> "Good Condition"
        healthScore >= 55 -> "Needs Attention"
        healthScore >= 40 -> "Poor Condition"
        else -> "Critical State"
    }
    
    val stars = when {
        healthScore >= 90 -> 5
        healthScore >= 80 -> 4
        healthScore >= 65 -> 3
        healthScore >= 50 -> 2
        healthScore >= 35 -> 1
        else -> 0
    }
    
    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            healthScoreColor.copy(alpha = 0.05f),
                            Color.White
                        )
                    )
                )
                .padding(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Health Score",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF495057)
                )
                
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(180.dp)
                ) {
                    // Outer ring
                    androidx.compose.foundation.Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(pulseScale)
                    ) {
                        val strokeWidth = 16.dp.toPx()
                        // Clamp healthScore to 0..100 range
                        val clampedScore = healthScore.coerceIn(0, 100)
                        val sweepAngle = (clampedScore / 100f) * 360f
                        
                        // Background circle
                        drawCircle(
                            color = healthScoreColor.copy(alpha = 0.1f),
                            style = Stroke(width = strokeWidth)
                        )
                        
                        // Progress arc
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    healthScoreColor,
                                    healthScoreColor.copy(alpha = 0.7f),
                                    healthScoreColor
                                )
                            ),
                            startAngle = -90f,
                            sweepAngle = sweepAngle,
                            useCenter = false,
                            style = Stroke(
                                width = strokeWidth,
                                cap = StrokeCap.Round
                            )
                        )
                    }
                    
                    // Score text
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "$healthScore",
                            fontSize = 56.sp,
                            fontWeight = FontWeight.Black,
                            color = healthScoreColor
                        )
                        Text(
                            text = "/ 100",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF6C757D)
                        )
                    }
                }
                
                Text(
                    text = healthScoreDescription,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = healthScoreColor
                )
                
                // Star rating
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(5) { index ->
                        Icon(
                            imageVector = if (index < stars) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = null,
                            tint = if (index < stars) Color(0xFFFFC107) else Color(0xFFDEE2E6),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

// Additional composables will be in the next part due to length...
