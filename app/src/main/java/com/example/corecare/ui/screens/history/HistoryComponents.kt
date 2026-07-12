package com.example.corecare.ui.screens.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.corecare.data.models.DailyReadingRecord
import kotlin.math.max

@OptIn(ExperimentalTextApi::class)
@Composable
fun PremiumTrendChart(
    title: String,
    subtitle: String,
    readings: List<DailyReadingRecord>,
    valueSelectors: List<(DailyReadingRecord) -> Float>,
    lineColors: List<Color>,
    yAxisLabel: String,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val axisTextStyle = TextStyle(
        color = Color(0xFF6C757D),
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium
    )
    
    // Animation for chart drawing
    val animationProgress = remember { Animatable(0f) }
    LaunchedEffect(readings, valueSelectors) {
        animationProgress.snapTo(0f)
        animationProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1000, easing = LinearOutSlowInEasing)
        )
    }
    
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .shadow(8.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Header (same as before)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF212529)
                    )
                    Text(
                        text = subtitle,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF6C757D)
                    )
                }
                
                Surface(
                    shape = CircleShape,
                    color = lineColors.firstOrNull()?.copy(alpha = 0.1f) ?: Color.Gray.copy(alpha = 0.1f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.TrendingUp,
                            contentDescription = null,
                            tint = lineColors.firstOrNull() ?: Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Scroll Hint (iOS Parity)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    imageVector = Icons.Default.TrendingUp,
                    contentDescription = null,
                    tint = (lineColors.firstOrNull() ?: Color.Gray).copy(alpha = 0.5f),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Swipe to explore detailed trends",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF6C757D),
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Chart Area with Horizontal Scroll for many points
            val scrollState = androidx.compose.foundation.rememberScrollState()
            val pointWidth = 60.dp
            val minChartWidth = if (readings.size > 7) pointWidth * readings.size else 0.dp
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .horizontalScroll(scrollState)
            ) {
                if (readings.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                        Text("No data available", color = Color.Gray)
                    }
                } else {
                    val chartWidthDp = if (minChartWidth > 0.dp) minChartWidth else 400.dp // Fallback or calculated
                    
                    Canvas(modifier = Modifier.width(chartWidthDp).fillMaxHeight()) {
                        val width = size.width
                        val height = size.height
                        val paddingL = 45.dp.toPx()
                        val paddingB = 40.dp.toPx()
                        val paddingT = 20.dp.toPx()
                        val paddingR = 20.dp.toPx()
                        
                        val chartW = width - paddingL - paddingR
                        val chartH = height - paddingT - paddingB
                        
                        // Calculate global min/max across all lines
                        val allValues = valueSelectors.flatMap { readings.map(it) }
                        val minVal = allValues.minOrNull() ?: 0f
                        val maxVal = allValues.maxOrNull() ?: 100f
                        val range = max(1f, maxVal - minVal)
                        
                        val yScale = chartH / (range * 1.3f)
                        val yOffset = minVal - (range * 0.15f)
                        
                        fun getX(index: Int): Float = paddingL + (index * chartW / (readings.size - 1).coerceAtLeast(1))
                        fun getY(value: Float): Float = height - paddingB - (value - yOffset) * yScale
                        
                        // Y-Axis Grid & Labels
                        val gridCount = 5
                        for (i in 0..gridCount) {
                            val gridY = height - paddingB - (i * chartH / gridCount)
                            drawLine(
                                color = Color(0xFFF1F3F5),
                                start = Offset(paddingL, gridY),
                                end = Offset(width - paddingR, gridY),
                                strokeWidth = 1.dp.toPx()
                            )
                            
                            val labelVal = yOffset + (i * range * 1.3f / gridCount)
                            val textLayout = textMeasurer.measure(labelVal.toInt().toString(), style = axisTextStyle)
                            drawText(
                                textLayoutResult = textLayout,
                                topLeft = Offset(paddingL - textLayout.size.width - 12.dp.toPx(), gridY - textLayout.size.height / 2)
                            )
                        }
                        
                        // Draw lines for each selector
                        valueSelectors.forEachIndexed { lineIdx, selector ->
                            val lineColor = lineColors.getOrElse(lineIdx) { Color.Gray }
                            val path = Path()
                            val fillPath = Path()
                            
                            readings.forEachIndexed { index, reading ->
                                if (index > readings.size * animationProgress.value) return@forEachIndexed
                                
                                val x = getX(index)
                                val y = getY(selector(reading))
                                
                                if (index == 0) {
                                    path.moveTo(x, y)
                                    fillPath.moveTo(x, height - paddingB)
                                    fillPath.lineTo(x, y)
                                } else {
                                    path.lineTo(x, y)
                                    fillPath.lineTo(x, y)
                                }
                                
                                if (index == (readings.size * animationProgress.value).toInt().coerceAtMost(readings.size - 1)) {
                                    fillPath.lineTo(x, height - paddingB)
                                    fillPath.close()
                                }
                            }
                            
                            // Draw Area
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(lineColor.copy(alpha = 0.2f), lineColor.copy(alpha = 0.0f)),
                                    startY = paddingT,
                                    endY = height - paddingB
                                )
                            )
                            
                            // Draw Line
                            drawPath(
                                path = path,
                                color = lineColor,
                                style = Stroke(width = 3.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round)
                            )
                            
                            // Draw Points & X-Labels
                            readings.forEachIndexed { index, reading ->
                                if (index > readings.size * animationProgress.value) return@forEachIndexed
                                
                                val x = getX(index)
                                val y = getY(selector(reading))
                                
                                drawCircle(Color.White, radius = 4.dp.toPx(), center = Offset(x, y))
                                drawCircle(lineColor, radius = 2.dp.toPx(), center = Offset(x, y))
                                
                                // X-Axis Labels (One label per 2-5 days depending on count)
                                val labelStep = when {
                                    readings.size <= 7 -> 1
                                    readings.size <= 14 -> 2
                                    else -> readings.size / 5
                                }
                                
                                if (lineIdx == 0 && (index % labelStep == 0 || index == readings.size - 1)) {
                                    val dateText = formatDateForChart(reading.date)
                                    val textLayout = textMeasurer.measure(dateText, style = axisTextStyle)
                                    drawText(
                                        textLayoutResult = textLayout,
                                        topLeft = Offset(x - textLayout.size.width / 2, height - paddingB + 12.dp.toPx())
                                    )
                                }
                            }
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Legend / Info
            if (title.contains("Blood Pressure", ignoreCase = true)) {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    LegendItem("Systolic", Color(0xFF9C27B0))
                    LegendItem("Diastolic", Color(0xFF2196F3))
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
            
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = Color(0xFFADB5BD),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Swipe to explore detailed trends over time",
                    fontSize = 11.sp,
                    color = Color(0xFFADB5BD)
                )
            }
        }
    }
}

// Logic Helpers
private fun formatDateForChart(dateString: String): String {
    return try {
        val inputFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        val outputFormat = java.text.SimpleDateFormat("MMM d", java.util.Locale.getDefault())
        val date = inputFormat.parse(dateString)
        if (date != null) outputFormat.format(date) else dateString
    } catch (e: Exception) {
        dateString
    }
}

@Composable
fun LegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(10.dp).background(color, CircleShape))
        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color(0xFF6C757D))
    }
}

@Composable
fun EnhancedHealthMetricCard(
    title: String,
    value: String,
    unit: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .padding(8.dp)
            .shadow(4.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.05f))
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.Start
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            if (value.contains("/")) {
                // Special layout for Blood Pressure
                val parts = value.split("/")
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = parts[0],
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF212529)
                    )
                    Text(
                        text = "/${parts[1]}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFADB5BD),
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = unit,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = color,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = value,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF212529)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = unit,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = color,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
            
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF212529)
            )
            
            Text(
                text = subtitle,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF6C757D)
            )
        }
    }
}
