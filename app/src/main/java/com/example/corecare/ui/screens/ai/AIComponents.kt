package com.example.corecare.ui.screens.ai

import androidx.compose.animation.core.*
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
import kotlin.random.Random
import com.example.corecare.data.models.*

@Composable
fun StressAnalysisCard(
    stressPercentage: Double,
    stressCategory: String,
    stressPattern: StressPattern,
    modifier: Modifier = Modifier
) {
    val stressColor = when (stressCategory) {
        "Low" -> Color(0xFF4CAF50)
        "Moderate" -> Color(0xFFFF9800)
        "High" -> Color(0xFFF44336)
        else -> Color(0xFF9E9E9E)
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
                .padding(24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    stressColor.copy(alpha = 0.3f),
                                    stressColor.copy(alpha = 0.1f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MonitorHeart,
                        contentDescription = null,
                        tint = stressColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Column {
                    Text(
                        text = "Stress Analysis",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF212529)
                    )
                    Text(
                        text = "Real-time monitoring",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF6C757D)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // Stress percentage bar
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${stressPercentage.toInt()}%",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = stressColor
                    )
                    
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = stressColor.copy(alpha = 0.15f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.5.dp,
                            stressColor.copy(alpha = 0.3f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stressCategory,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = stressColor
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                // Progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFE9ECEF))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction = (stressPercentage / 100).coerceIn(0.0, 1.0).toFloat())
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        stressColor,
                                        stressColor.copy(alpha = 0.8f)
                                    )
                                )
                            )
                    )
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Pattern: ${stressPattern.displayName}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF6C757D)
                    )
                    Text(
                        text = stressPattern.trend,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = stressColor
                    )
                }
            }
        }
    }
}

@Composable
fun LiveVitalMonitoring(
    heartbeat: Int?,
    systolic: Int?,
    diastolic: Int?,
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
            Text(
                text = "Live Vital Monitoring",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF212529)
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Heart Rate
                VitalCard(
                    icon = Icons.Default.Favorite,
                    value = heartbeat?.toString() ?: "--",
                    unit = "BPM",
                    label = "Heart Rate",
                    color = when {
                        heartbeat == null -> Color(0xFF9E9E9E)
                        heartbeat < 60 -> Color(0xFF2196F3)
                        heartbeat <= 100 -> Color(0xFF4CAF50)
                        heartbeat <= 120 -> Color(0xFFFF9800)
                        else -> Color(0xFFF44336)
                    },
                    status = when {
                        heartbeat == null -> "No Data"
                        heartbeat < 60 -> "Low"
                        heartbeat <= 100 -> "Normal"
                        heartbeat <= 120 -> "Elevated"
                        else -> "High"
                    },
                    modifier = Modifier.weight(1f)
                )
                
                // Blood Pressure
                VitalCard(
                    icon = Icons.Default.Bloodtype,
                    value = if (systolic != null && diastolic != null) "$systolic/$diastolic" else "--/--",
                    unit = "mmHg",
                    label = "Blood Pressure",
                    color = when {
                        systolic == null -> Color(0xFF9E9E9E)
                        systolic < 90 -> Color(0xFF2196F3)
                        systolic <= 120 -> Color(0xFF4CAF50)
                        systolic <= 130 -> Color(0xFFFF9800)
                        else -> Color(0xFFF44336)
                    },
                    status = when {
                        systolic == null -> "No Data"
                        systolic < 90 -> "Low"
                        systolic <= 120 -> "Normal"
                        systolic <= 130 -> "Elevated"
                        else -> "High"
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun VitalCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    unit: String,
    label: String,
    color: Color,
    status: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.08f),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(16.dp)
                    )
                }
                
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = color.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = status,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = color,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF212529)
            )
            
            Text(
                text = unit,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF6C757D)
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF6C757D),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun RiskAssessmentSection(
    cardiacStress: Double,
    autonomicBalance: Double,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = "Risk Assessment",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF212529),
            modifier = Modifier.padding(bottom = 12.dp)
        )
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RiskCard(
                title = "Cardiac Stress",
                value = cardiacStress,
                icon = Icons.Default.MonitorHeart,
                color = when {
                    cardiacStress < 0.3 -> Color(0xFF4CAF50)
                    cardiacStress < 0.6 -> Color(0xFFFFC107)
                    cardiacStress < 0.8 -> Color(0xFFFF9800)
                    else -> Color(0xFFF44336)
                },
                description = when {
                    cardiacStress < 0.3 -> "Low Impact"
                    cardiacStress < 0.6 -> "Moderate Load"
                    cardiacStress < 0.8 -> "High Strain"
                    else -> "Critical Stress"
                },
                modifier = Modifier.weight(1f)
            )
            
            RiskCard(
                title = "Autonomic Balance",
                value = autonomicBalance,
                icon = Icons.Default.Psychology,
                color = when {
                    autonomicBalance >= 0.7 -> Color(0xFF4CAF50)
                    autonomicBalance >= 0.5 -> Color(0xFF2196F3)
                    autonomicBalance >= 0.3 -> Color(0xFFFF9800)
                    else -> Color(0xFFF44336)
                },
                description = when {
                    autonomicBalance >= 0.7 -> "Excellent"
                    autonomicBalance >= 0.5 -> "Good"
                    autonomicBalance >= 0.3 -> "Impaired"
                    else -> "Dysfunction"
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun RiskCard(
    title: String,
    value: Double,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    description: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.shadow(6.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(55.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.15f))
                    .border(2.dp, color.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(26.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = "${(value * 100).toInt()}%",
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = color
            )
            
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF212529),
                textAlign = TextAlign.Center
            )
            
            Text(
                text = description,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF6C757D),
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Risk level indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(5) { index ->
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(
                                if (index < (value * 5).toInt()) color else color.copy(alpha = 0.2f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun ParticleBackground(
    modifier: Modifier = Modifier,
    particleAnimation: Boolean
) {
    Box(modifier = modifier) {
        repeat(12) { index ->
            val randomX = remember { Random.nextFloat() }
            val randomY = remember { Random.nextFloat() }
            val randomSize = remember { Random.nextInt(30, 70) }
            
            val infiniteTransition = rememberInfiniteTransition(label = "particle_$index")
            val scale by infiniteTransition.animateFloat(
                initialValue = Random.nextFloat() * 0.4f + 0.6f,
                targetValue = Random.nextFloat() * 0.4f + 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = Random.nextInt(3000, 6000),
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "particle_scale_$index"
            )
            
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(
                        x = (randomX * 300).dp,
                        y = (randomY * 600).dp
                    )
                    .size(randomSize.dp)
                    .scale(if (particleAnimation) scale else 1f)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF2196F3).copy(alpha = 0.12f),
                                Color(0xFF2196F3).copy(alpha = 0.04f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
    }
}

// Continue with more composables in the next file...
