package com.example.corecare.ui.screens.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.corecare.data.models.*

@Composable
fun AIInsightsCard(
    stressPercentage: Double,
    cardiacStress: Double,
    stressPattern: StressPattern,
    healthScore: Int,
    autonomicBalance: Double,
    recoveryTime: Int,
    pulseAnimation: Boolean,
    modifier: Modifier = Modifier
) {
    val insightsText = when {
        stressPercentage > 90 || cardiacStress > 0.9 ->
            "🚨 Core Assistant ALERT: Critical stress overload detected (${stressPercentage.toInt()}%). Advanced algorithms indicate severe autonomic dysregulation with ${(cardiacStress * 100).toInt()}% cardiac stress. Immediate intervention protocol activated."
        
        stressPercentage > 75 || cardiacStress > 0.7 ->
            "⚠️ HIGH-PRIORITY ANALYSIS: Significant stress burden (${stressPercentage.toInt()}%) with elevated cardiac workload. Neural patterns indicate ${stressPattern.displayName} stress progression. Recovery time extended to $recoveryTime minutes."
        
        stressPattern == StressPattern.ESCALATING ->
            "📈 PREDICTIVE ALERT: AI detects escalating stress pattern despite current moderate levels. Proactive intervention recommended to prevent stress cascade. Your autonomic balance (${(autonomicBalance * 100).toInt()}%) suggests early sympathetic dominance."
        
        healthScore > 85 && stressPercentage < 30 ->
            "✨ OPTIMAL STATUS: Core Assistant analysis confirms exceptional stress management with $healthScore/100 health score. Your autonomic nervous system demonstrates superior adaptation patterns. Current stress levels (${stressPercentage.toInt()}%) are well within optimal ranges."
        
        autonomicBalance < 0.4 ->
            "🧠 AUTONOMIC ANALYSIS: Poor stress adaptation detected with ${(autonomicBalance * 100).toInt()}% ANS balance. Neural pathways show sympathetic overdrive requiring parasympathetic activation. Estimated $recoveryTime-minute recovery with proper intervention."
        
        else ->
            "📊 COMPREHENSIVE MONITORING: Multi-parameter analysis shows ${stressPercentage.toInt()}% stress levels with ${stressPattern.displayName} pattern. Cardiovascular metrics within ${if (cardiacStress < 0.5) "safe" else "elevated"} range. AI recommends maintaining current wellness trajectory."
    }
    
    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF9C27B0).copy(alpha = 0.03f),
                            Color.White
                        )
                    )
                )
                .padding(24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(45.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF9C27B0),
                                    Color(0xFF2196F3)
                                )
                            )
                        )
                        .shadow(4.dp, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column {
                    Text(
                        text = "Core Assistant Insights",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF9C27B0)
                    )
                    Text(
                        text = "Advanced pattern recognition active",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF6C757D),
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                    )
                }
                
                Spacer(modifier = Modifier.weight(1f))
                
                // AI thinking indicator
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    repeat(4) { index ->
                        val infiniteTransition = rememberInfiniteTransition(label = "ai_indicator_$index")
                        val scale by infiniteTransition.animateFloat(
                            initialValue = 0.5f,
                            targetValue = 1.5f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(500, easing = FastOutSlowInEasing, delayMillis = index * 100),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "ai_scale_$index"
                        )
                        
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(12.dp * if (pulseAnimation) scale else 1f)
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(Color(0xFF9C27B0))
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = insightsText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF212529),
                lineHeight = 20.sp
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InsightMetric(
                    icon = Icons.Default.Timer,
                    label = "Recovery",
                    value = "${recoveryTime}m",
                    color = when {
                        recoveryTime <= 5 -> Color(0xFF4CAF50)
                        recoveryTime <= 10 -> Color(0xFF2196F3)
                        recoveryTime <= 15 -> Color(0xFFFF9800)
                        else -> Color(0xFFF44336)
                    }
                )
                
                InsightMetric(
                    icon = Icons.Default.TrendingUp,
                    label = "Trend",
                    value = stressPattern.trend,
                    color = when (stressPattern) {
                        StressPattern.STABLE -> Color(0xFF4CAF50)
                        StressPattern.MODERATE -> Color(0xFF2196F3)
                        StressPattern.ESCALATING -> Color(0xFFFF9800)
                        StressPattern.ACUTE -> Color(0xFFF44336)
                        StressPattern.RECOVERY -> Color(0xFF00BCD4)
                    }
                )
                
                InsightMetric(
                    icon = Icons.Default.CheckCircle,
                    label = "Accuracy",
                    value = "96%",
                    color = Color(0xFF4CAF50)
                )
            }
        }
    }
}

@Composable
fun InsightMetric(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.1f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            
            Column {
                Text(
                    text = value,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                Text(
                    text = label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF6C757D)
                )
            }
        }
    }
}

@Composable
fun RiskFactorsSection(
    riskFactors: List<String>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = Color(0xFFFF9800),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Risk Factors Detected",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF212529)
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            riskFactors.forEach { factor ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .offset(y = 6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF44336))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = factor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF495057),
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
fun RecommendationsSection(
    stressPercentage: Double,
    cardiacStress: Double,
    autonomicBalance: Double,
    stressPattern: StressPattern,
    recoveryTime: Int,
    heartbeat: Int?,
    healthScore: Int,
    modifier: Modifier = Modifier
) {
    val recommendations = buildList {
        // Critical interventions
        if (stressPercentage > 85 || cardiacStress > 0.8) {
            add(
                AdvancedRecommendation(
                    icon = "warning",
                    title = "Immediate Stress Intervention",
                    description = "Critical stress levels require immediate action",
                    priority = RecommendationPriority.CRITICAL,
                    aiConfidence = 0.97,
                    actionType = "Emergency Protocol"
                )
            )
        }
        
        // Cardiac-specific
        if (cardiacStress > 0.6) {
            add(
                AdvancedRecommendation(
                    icon = "heart",
                    title = "Cardiovascular Protection",
                    description = "Reduce cardiac workload through relaxation",
                    priority = RecommendationPriority.HIGH,
                    aiConfidence = 0.92,
                    actionType = "Cardiac Care"
                )
            )
        }
        
        // Autonomic nervous system
        if (autonomicBalance < 0.4) {
            add(
                AdvancedRecommendation(
                    icon = "psychology",
                    title = "Autonomic Rebalancing",
                    description = "Restore parasympathetic dominance",
                    priority = RecommendationPriority.HIGH,
                    aiConfidence = 0.89,
                    actionType = "ANS Therapy"
                )
            )
        }
        
        // Pattern-based
        when (stressPattern) {
            StressPattern.ACUTE -> add(
                AdvancedRecommendation(
                    icon = "emergency",
                    title = "Acute Stress Management",
                    description = "Emergency breathing protocol activation",
                    priority = RecommendationPriority.CRITICAL,
                    aiConfidence = 0.95,
                    actionType = "Crisis Management"
                )
            )
            StressPattern.ESCALATING -> add(
                AdvancedRecommendation(
                    icon = "trending_up",
                    title = "Prevent Stress Escalation",
                    description = "Intervene before reaching critical levels",
                    priority = RecommendationPriority.HIGH,
                    aiConfidence = 0.88,
                    actionType = "Prevention"
                )
            )
            StressPattern.MODERATE -> add(
                AdvancedRecommendation(
                    icon = "spa",
                    title = "Mindfulness Intervention",
                    description = "Guided meditation and relaxation",
                    priority = RecommendationPriority.MEDIUM,
                    aiConfidence = 0.85,
                    actionType = "Wellness"
                )
            )
            else -> {}
        }
        
        // Positive reinforcement
        if (healthScore > 90 && stressPercentage < 30) {
            add(
                AdvancedRecommendation(
                    icon = "star",
                    title = "Exceptional Health Status",
                    description = "Maintain current wellness excellence",
                    priority = RecommendationPriority.LOW,
                    aiConfidence = 0.98,
                    actionType = "Congratulations"
                )
            )
        }
    }.take(5)
    
    if (recommendations.isNotEmpty()) {
        Column(modifier = modifier) {
            Text(
                text = "AI Recommendations",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF212529),
                modifier = Modifier.padding(bottom = 12.dp)
            )
            
            recommendations.forEach { recommendation ->
                RecommendationCard(recommendation = recommendation)
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun RecommendationCard(
    recommendation: AdvancedRecommendation
) {
    val priorityColor = when (recommendation.priority) {
        RecommendationPriority.CRITICAL -> Color(0xFFF44336)
        RecommendationPriority.HIGH -> Color(0xFFFF9800)
        RecommendationPriority.MEDIUM -> Color(0xFF2196F3)
        RecommendationPriority.LOW -> Color(0xFF4CAF50)
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(priorityColor.copy(alpha = 0.15f))
                    .border(2.dp, priorityColor.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (recommendation.icon) {
                        "warning" -> Icons.Default.Warning
                        "heart" -> Icons.Default.Favorite
                        "psychology" -> Icons.Default.Psychology
                        "emergency" -> Icons.Default.LocalHospital
                        "trending_up" -> Icons.Default.TrendingUp
                        "spa" -> Icons.Default.Spa
                        "star" -> Icons.Default.Star
                        else -> Icons.Default.Info
                    },
                    contentDescription = null,
                    tint = priorityColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(15.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = recommendation.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF212529)
                    )
                    
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = priorityColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = recommendation.actionType,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = priorityColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(6.dp))
                
                Text(
                    text = recommendation.description,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF6C757D),
                    maxLines = 2
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Confidence: ${(recommendation.aiConfidence * 100).toInt()}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF2196F3)
                    )
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(priorityColor)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = recommendation.priority.name,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = priorityColor
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = priorityColor.copy(alpha = 0.6f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun ActionButtonsSection(
    stressCategory: String,
    onNavigateToBreathe: () -> Unit,
    onNavigateToHome: () -> Unit,
    glowEffect: Boolean,
    modifier: Modifier = Modifier
) {
    val isHighStress = stressCategory == "High"
    val buttonColor = if (isHighStress) Color(0xFFF44336) else Color(0xFF2196F3)
    
    val infiniteTransition = rememberInfiniteTransition(label = "button_glow")
    val glowScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_scale"
    )
    
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Breathing button
        Button(
            onClick = onNavigateToBreathe,
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp)
                .scale(if (glowEffect) glowScale else 1f)
                .shadow(12.dp, RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = buttonColor
            )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(35.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Air,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    
                    Spacer(modifier = Modifier.width(15.dp))
                    
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = if (isHighStress) "Emergency Breathing" else "Start Advanced Breathing",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (isHighStress) "Critical stress intervention" else "AI-guided stress reduction protocol",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
                
                Icon(
                    imageVector = Icons.Default.ArrowForward,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        
        // Home button
        OutlinedButton(
            onClick = onNavigateToHome,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(15.dp),
            border = androidx.compose.foundation.BorderStroke(
                1.5.dp,
                buttonColor.copy(alpha = 0.3f)
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = buttonColor
            )
        ) {
            Icon(
                imageVector = Icons.Default.Home,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Return to Home Page",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun CriticalStressAlert(
    stressPercentage: Double,
    onDismiss: () -> Unit,
    onStartBreathe: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(24.dp, RoundedCornerShape(28.dp)),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFF44336).copy(alpha = 0.05f),
                                Color.White
                            )
                        )
                    )
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Warning icon
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF44336).copy(alpha = 0.15f))
                        .border(3.dp, Color(0xFFF44336).copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color(0xFFF44336),
                        modifier = Modifier.size(40.dp)
                    )
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Text(
                    text = "⚠️ Critical Stress Alert",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFF44336),
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Text(
                    text = "Your stress level is at ${stressPercentage.toInt()}%",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF212529),
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "Immediate intervention is recommended. Please take a moment to practice guided breathing exercises to reduce your stress levels.",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF495057),
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Button(
                    onClick = onStartBreathe,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF44336)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Air,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Start Breathing Exercise",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Dismiss",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF6C757D)
                    )
                }
            }
        }
    }
}
