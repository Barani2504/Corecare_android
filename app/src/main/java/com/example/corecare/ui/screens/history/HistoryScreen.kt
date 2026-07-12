package com.example.corecare.ui.screens.history

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.corecare.data.UserManager
import com.example.corecare.data.models.*
import com.example.corecare.network.ApiClient
import com.example.corecare.navigation.Screen
import com.example.corecare.ui.theme.LocalCoreCareColors
import kotlinx.coroutines.launch

@Composable
fun HistoryScreen(
    navController: androidx.navigation.NavController,
    onNavigateBack: () -> Unit,
    onNavigateToHome: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userManager = UserManager.getInstance(context)
    val currentUserId by userManager.userIdFlow.collectAsState(initial = 0)
    val colorScheme = MaterialTheme.colorScheme
    val coreCareColors = LocalCoreCareColors.current
    
    // State
    var selectedTimeFrame by remember { mutableStateOf(TimeFrame.WEEKLY) }
    var isLoading by remember { mutableStateOf(true) }
    var reportSummary by remember { mutableStateOf<ReportSummary?>(null) }
    var dailyReadings by remember { mutableStateOf<List<DailyReadingRecord>>(emptyList()) }
    var riskAssessment by remember { mutableStateOf<CardiacRiskAssessment?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    // Animation states
    var headerAnimated by remember { mutableStateOf(false) }
    var statsAnimated by remember { mutableStateOf(false) }
    var chartsAnimated by remember { mutableStateOf(false) }
    
    // Fetch data
    fun fetchReport() {
        val userId = currentUserId ?: 0
        if (userId <= 0) {
            // Demo data
            isLoading = false
            reportSummary = ReportSummary(avgBpm = 72.5, minBpm = 58, maxBpm = 98, avgBpSystolic = 118, avgBpDiastolic = 76, avgHrv = 45.0, restingHeartRate = 62.0, recoveryHeartRate = 85.0)
            dailyReadings = listOf(
                DailyReadingRecord("Mon", 70.0, 115, 75, 5, 42.0),
                DailyReadingRecord("Tue", 72.0, 118, 76, 4, 44.0),
                DailyReadingRecord("Wed", 75.0, 120, 78, 6, 46.0),
                DailyReadingRecord("Thu", 71.0, 116, 74, 5, 43.0),
                DailyReadingRecord("Fri", 73.0, 119, 77, 4, 45.0),
                DailyReadingRecord("Sat", 74.0, 121, 79, 3, 47.0),
                DailyReadingRecord("Sun", 72.0, 118, 76, 4, 44.0)
            )
            riskAssessment = CardiacRiskAssessment(riskScore = 15, riskLevel = "Low", factors = listOf("Healthy HRV", "Stable BP"), recommendations = listOf("Maintain routine", "Check weekly"))
            return
        }
        
        scope.launch {
            isLoading = true
            try {
                val reportResponse = when (selectedTimeFrame) {
                    TimeFrame.DAILY -> ApiClient.apiService.getDailyReport(userId)
                    TimeFrame.WEEKLY -> ApiClient.apiService.getWeeklyReport(userId)
                    TimeFrame.MONTHLY -> ApiClient.apiService.getMonthlyReport(userId)
                }
                
                if (reportResponse.status == "success") {
                    reportSummary = reportResponse.summary
                    dailyReadings = reportResponse.dailyReadings ?: emptyList()
                }
                
                try {
                    val riskResponse = ApiClient.apiService.getRiskAssessment(userId)
                    if (riskResponse.riskScore >= 0) {
                        riskAssessment = riskResponse
                    }
                } catch (e: Exception) {}
                
            } catch (e: Exception) {
                errorMessage = "Network connection issue"
            } finally {
                isLoading = false
            }
        }
    }
    
    LaunchedEffect(currentUserId, selectedTimeFrame) {
        if ((currentUserId ?: 0) > 0) fetchReport()
        else fetchReport() // Trigger demo data if no user
        
        kotlinx.coroutines.delay(100)
        headerAnimated = true
        kotlinx.coroutines.delay(150)
        statsAnimated = true
        kotlinx.coroutines.delay(150)
        chartsAnimated = true
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (coreCareColors.isDark) {
                        listOf(Color(0xFF0D0F14), Color(0xFF141824))
                    } else {
                        listOf(Color(0xFFF8F9FD), Color(0xFFEFF2F8))
                    }
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            item {
                HistoryHeader(animated = headerAnimated)
            }
            
            if (!isLoading && dailyReadings.isEmpty() && reportSummary == null) {
                item {
                    EmptyHistoryState(animated = statsAnimated)
                }
            } else {
                item {
                    HeroStatsSection(summary = reportSummary, animated = statsAnimated)
                }
                
                item {
                    riskAssessment?.let { assessment ->
                        RiskAssessmentCard(assessment = assessment, animated = statsAnimated)
                    }
                }
                
                item {
                    TimeFrameSelector(
                        selectedTimeFrame = selectedTimeFrame,
                        onTimeFrameSelected = { selectedTimeFrame = it },
                        animated = chartsAnimated
                    )
                }
                
                item {
                    DailyReadingsSection(readings = dailyReadings, animated = chartsAnimated)
                }
                
                item {
                    TrendChartsSection(readings = dailyReadings, animated = chartsAnimated)
                }
                
                item {
                    ActionButtons(
                        onViewDetailedReport = { 
                            navController.navigate(Screen.DetailedReport.createRoute(currentUserId ?: 0, selectedTimeFrame.name))
                        },
                        onExportData = { 
                            navController.navigate(Screen.ExportReport.createRoute(currentUserId ?: 0, selectedTimeFrame.name))
                        },
                        animated = chartsAnimated
                    )
                }
            }
        }
        
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colorScheme.background.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = colorScheme.primary)
            }
        }
    }
}

@Composable
fun HistoryHeader(animated: Boolean) {
    val colorScheme = MaterialTheme.colorScheme
    val coreCareColors = LocalCoreCareColors.current
    
    AnimatedVisibility(
        visible = animated,
        enter = fadeIn() + slideInVertically(initialOffsetY = { -50 })
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Text(
                text = "Health Intelligence",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colorScheme.primary,
                letterSpacing = 0.5.sp
            )
            Text(
                text = "Heart Diagnostics",
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                color = colorScheme.onBackground
            )
        }
    }
}

@Composable
fun EmptyHistoryState(animated: Boolean) {
    val coreCareColors = LocalCoreCareColors.current
    val colorScheme = MaterialTheme.colorScheme
    
    AnimatedVisibility(
        visible = animated,
        enter = fadeIn() + scaleIn(initialScale = 0.9f)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(24.dp).shadow(12.dp, RoundedCornerShape(32.dp)),
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = coreCareColors.cardBackground)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.History, contentDescription = null, tint = colorScheme.primary, modifier = Modifier.size(64.dp))
                Spacer(modifier = Modifier.height(20.dp))
                Text("Vital History Empty", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colorScheme.onBackground)
                Text(
                    "Start your first heart rate measurement to see trends.",
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
fun HeroStatsSection(summary: ReportSummary?, animated: Boolean) {
    val colorScheme = MaterialTheme.colorScheme
    AnimatedVisibility(
        visible = animated,
        enter = fadeIn() + expandVertically()
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp)) {
            Text("Vitals Summary", fontSize = 20.sp, fontWeight = FontWeight.Black, color = colorScheme.onBackground, modifier = Modifier.padding(bottom = 16.dp))
            
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    EnhancedStatCard("Avg BPM", "${summary?.avgBpm?.toInt() ?: "--"}", "BPM", Icons.Default.Favorite, Color(0xFFFF3B30), Modifier.weight(1f))
                    EnhancedStatCard("Avg BP", "${summary?.avgBpSystolic ?: "--"}/${summary?.avgBpDiastolic ?: "--"}", "mmHg", Icons.Default.Bloodtype, Color(0xFFAF52DE), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    EnhancedStatCard("Avg HRV", "${summary?.avgHrv?.toInt() ?: "--"}", "ms", Icons.Default.Waves, Color(0xFF34C759), Modifier.weight(1f))
                    EnhancedStatCard("Resting", "${summary?.restingHeartRate?.toInt() ?: "--"}", "BPM", Icons.Default.NightsStay, Color(0xFF007AFF), Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun EnhancedStatCard(title: String, value: String, unit: String, icon: ImageVector, color: Color, modifier: Modifier) {
    val coreCareColors = LocalCoreCareColors.current
    val colorScheme = MaterialTheme.colorScheme
    
    Card(
        modifier = modifier.shadow(8.dp, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = coreCareColors.cardBackground)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Box(modifier = Modifier.size(40.dp).background(color.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(value, fontSize = 24.sp, fontWeight = FontWeight.Black, color = colorScheme.onBackground)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(unit, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color)
                Spacer(modifier = Modifier.width(4.dp))
                Text(title, fontSize = 11.sp, color = colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun RiskAssessmentCard(assessment: CardiacRiskAssessment, animated: Boolean) {
    val coreCareColors = LocalCoreCareColors.current
    val colorScheme = MaterialTheme.colorScheme
    val riskColor = when(assessment.riskLevel.lowercase()) {
        "low" -> Color(0xFF34C759)
        "moderate" -> Color(0xFFFF9500)
        "high" -> Color(0xFFFF3B30)
        else -> Color.Gray
    }
    
    AnimatedVisibility(visible = animated, enter = fadeIn() + slideInHorizontally()) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(24.dp).shadow(10.dp, RoundedCornerShape(28.dp)),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = coreCareColors.cardBackground)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(12.dp).background(riskColor, CircleShape))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Stability Score: ${assessment.riskScore}%", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = colorScheme.onBackground)
                }
                Text("Health Risk: ${assessment.riskLevel.uppercase()}", fontSize = 13.sp, fontWeight = FontWeight.Black, color = riskColor, modifier = Modifier.padding(top = 8.dp))
                
                Spacer(modifier = Modifier.height(16.dp))
                assessment.recommendations.take(2).forEach { rec ->
                    Row(modifier = Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = riskColor, modifier = Modifier.size(14.dp).padding(top = 2.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(rec, fontSize = 13.sp, color = colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun TimeFrameSelector(selectedTimeFrame: TimeFrame, onTimeFrameSelected: (TimeFrame) -> Unit, animated: Boolean) {
    val colorScheme = MaterialTheme.colorScheme
    val coreCareColors = LocalCoreCareColors.current

    AnimatedVisibility(visible = animated, enter = fadeIn()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TimeFrame.entries.forEach { tf ->
                val isSelected = selectedTimeFrame == tf
                Surface(
                    modifier = Modifier.weight(1f).clickable { onTimeFrameSelected(tf) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) colorScheme.primary else coreCareColors.cardBackground,
                    shadowElevation = if (isSelected) 6.dp else 2.dp
                ) {
                    Text(
                        tf.displayName, 
                        modifier = Modifier.padding(vertical = 12.dp), 
                        textAlign = TextAlign.Center,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun DailyReadingsSection(readings: List<DailyReadingRecord>, animated: Boolean) {
    val colorScheme = MaterialTheme.colorScheme
    AnimatedVisibility(visible = animated, enter = fadeIn() + slideInVertically()) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            Text("Vitals History", fontSize = 20.sp, fontWeight = FontWeight.Black, color = colorScheme.onBackground, modifier = Modifier.padding(horizontal = 24.dp).padding(bottom = 12.dp))
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                readings.forEach { DailyReadingCard(it) }
            }
        }
    }
}

@Composable
fun DailyReadingCard(reading: DailyReadingRecord) {
    val coreCareColors = LocalCoreCareColors.current
    val colorScheme = MaterialTheme.colorScheme
    
    Surface(
        modifier = Modifier
            .width(160.dp)
            .height(190.dp)
            .shadow(
                elevation = 8.dp, 
                shape = RoundedCornerShape(28.dp),
                spotColor = colorScheme.primary.copy(alpha = 0.2f)
            ),
        shape = RoundedCornerShape(28.dp),
        color = coreCareColors.cardBackground
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header with Date - Colored Strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colorScheme.primary.copy(alpha = 0.08f))
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = reading.date,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.primary,
                    letterSpacing = 0.5.sp
                )
            }
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 16.dp, top = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Heart Rate Section
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFFF3B30),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${reading.avgBpm.toInt()}",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = colorScheme.onBackground
                        )
                    }
                    Text(
                        text = "Avg BPM",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        letterSpacing = 0.4.sp
                    )
                }
                
                // Blood Pressure Badge
                Surface(
                    color = Color(0xFFAF52DE).copy(alpha = 0.08f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFAF52DE).copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bloodtype,
                            contentDescription = null,
                            tint = Color(0xFFAF52DE),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${reading.avgSystolic}/${reading.avgDiastolic}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFAF52DE)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TrendChartsSection(readings: List<DailyReadingRecord>, animated: Boolean) {
    val colorScheme = MaterialTheme.colorScheme
    AnimatedVisibility(visible = animated, enter = fadeIn() + expandVertically()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Heart Rate Chart
            Text(
                "Heart Rate Trend",
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                color = colorScheme.onBackground
            )
            LineChart(
                readings = readings,
                lines = listOf(
                    ChartLine("BPM", Color(0xFFFF3B30)) { it.avgBpm.toFloat() }
                ),
                yLabel = "bpm",
                emptyText = "No heart rate data"
            )

            // Blood Pressure Chart
            Text(
                "Blood Pressure Trend",
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                color = colorScheme.onBackground
            )
            LineChart(
                readings = readings,
                lines = listOf(
                    ChartLine("Systolic", Color(0xFFAF52DE)) { it.avgSystolic.toFloat() },
                    ChartLine("Diastolic", Color(0xFF5CA3FF)) { it.avgDiastolic.toFloat() }
                ),
                yLabel = "mmHg",
                emptyText = "No blood pressure data"
            )
        }
    }
}

/** Describes a single line series on the chart */
data class ChartLine(
    val label: String,
    val color: Color,
    val valueSelector: (DailyReadingRecord) -> Float
)

/**
 * Pure Canvas multi-line chart with:
 * - Smooth bezier curves
 * - Gradient area fill under each line
 * - Dot markers at each data point
 * - Y-axis guide lines + labels
 * - X-axis date labels
 * - Legend
 * - Animated draw-on reveal
 */
@Composable
fun LineChart(
    readings: List<DailyReadingRecord>,
    lines: List<ChartLine>,
    yLabel: String,
    emptyText: String
) {
    val coreCareColors = LocalCoreCareColors.current
    val colorScheme = MaterialTheme.colorScheme

    // Animate draw progress 0→1 on first composition
    val drawProgress = remember { Animatable(0f) }
    LaunchedEffect(readings) {
        drawProgress.snapTo(0f)
        drawProgress.animateTo(1f, animationSpec = tween(900, easing = FastOutSlowInEasing))
    }
    val progress by drawProgress.asState()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = coreCareColors.cardBackground)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Legend
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                lines.forEach { line ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(line.color, CircleShape)
                        )
                        Text(
                            line.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = line.color
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    yLabel,
                    fontSize = 11.sp,
                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }

            if (readings.isEmpty() || lines.all { line -> readings.all { line.valueSelector(it) == 0f } }) {
                // Empty state
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.ShowChart,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            emptyText,
                            fontSize = 13.sp,
                            color = colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                }
            } else {
                // Compute global min/max across all lines for consistent Y scale
                val allValues = lines.flatMap { line -> readings.map { line.valueSelector(it) } }.filter { it > 0f }
                val rawMin = (allValues.minOrNull() ?: 0f)
                val rawMax = (allValues.maxOrNull() ?: 100f)
                val padding = ((rawMax - rawMin) * 0.2f).coerceAtLeast(10f)
                val yMin = (rawMin - padding).coerceAtLeast(0f)
                val yMax = rawMax + padding
                val yRange = (yMax - yMin).coerceAtLeast(1f)

                val gridColor = colorScheme.onSurface.copy(alpha = 0.08f)
                val labelColor = colorScheme.onSurfaceVariant.copy(alpha = 0.55f)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                ) {
                    val leftPad = 44f
                    val rightPad = 12f
                    val topPad = 8f
                    val bottomPad = 42f
                    val chartW = size.width - leftPad - rightPad
                    val chartH = size.height - topPad - bottomPad
                    val n = readings.size

                    // Y-axis grid lines + labels (4 lines)
                    val gridCount = 4
                    for (i in 0..gridCount) {
                        val frac = i.toFloat() / gridCount
                        val y = topPad + chartH * (1f - frac)
                        val value = yMin + yRange * frac
                        // Grid line
                        drawLine(
                            color = gridColor,
                            start = Offset(leftPad, y),
                            end = Offset(leftPad + chartW, y),
                            strokeWidth = 1f
                        )
                        // Y label
                        drawContext.canvas.nativeCanvas.drawText(
                            value.toInt().toString(),
                            leftPad - 8f,
                            y + 6f,
                            android.graphics.Paint().apply {
                                color = android.graphics.Color.argb(
                                    (labelColor.alpha * 255).toInt(),
                                    (labelColor.red * 255).toInt(),
                                    (labelColor.green * 255).toInt(),
                                    (labelColor.blue * 255).toInt()
                                )
                                textSize = 22f
                                textAlign = android.graphics.Paint.Align.RIGHT
                            }
                        )
                    }

                    // X-axis date labels + tick marks
                    readings.forEachIndexed { idx, record ->
                        val x = leftPad + (if (n > 1) idx.toFloat() / (n - 1) else 0.5f) * chartW
                        val yBottom = topPad + chartH
                        drawLine(
                            color = gridColor,
                            start = Offset(x, yBottom),
                            end = Offset(x, yBottom + 4f),
                            strokeWidth = 1.5f
                        )
                        val label = record.date.takeLast(5) // "MM-dd"
                        drawContext.canvas.nativeCanvas.drawText(
                            label,
                            x,
                            yBottom + 28f,
                            android.graphics.Paint().apply {
                                color = android.graphics.Color.argb(
                                    (labelColor.alpha * 255).toInt(),
                                    (labelColor.red * 255).toInt(),
                                    (labelColor.green * 255).toInt(),
                                    (labelColor.blue * 255).toInt()
                                )
                                textSize = 22f
                                textAlign = android.graphics.Paint.Align.CENTER
                            }
                        )
                    }

                    // Draw each data series
                    lines.forEach { line ->
                        val values = readings.map { line.valueSelector(it) }
                        val points = values.mapIndexed { idx, v ->
                            val x = leftPad + (if (n > 1) idx.toFloat() / (n - 1) else 0.5f) * chartW
                            val yNorm = ((v - yMin) / yRange).coerceIn(0f, 1f)
                            Offset(x, topPad + chartH * (1f - yNorm))
                        }

                        // How many points to draw based on animation progress
                        val drawUpTo = ((points.size - 1) * progress).toInt().coerceIn(0, points.size - 1)
                        val partialEnd = if (points.size > 1 && drawUpTo < points.size - 1) {
                            val frac = ((points.size - 1) * progress) - drawUpTo
                            Offset(
                                points[drawUpTo].x + (points[drawUpTo + 1].x - points[drawUpTo].x) * frac,
                                points[drawUpTo].y + (points[drawUpTo + 1].y - points[drawUpTo].y) * frac
                            )
                        } else points.last()

                        val visiblePoints = points.take(drawUpTo + 1).toMutableList()
                        if (visiblePoints.size < points.size) visiblePoints.add(partialEnd)

                        if (visiblePoints.size >= 2) {
                            // Gradient fill under line
                            val fillPath = Path().apply {
                                moveTo(visiblePoints.first().x, topPad + chartH)
                                lineTo(visiblePoints.first().x, visiblePoints.first().y)
                                for (i in 1 until visiblePoints.size) {
                                    val cp1x = (visiblePoints[i - 1].x + visiblePoints[i].x) / 2f
                                    cubicTo(cp1x, visiblePoints[i - 1].y, cp1x, visiblePoints[i].y, visiblePoints[i].x, visiblePoints[i].y)
                                }
                                lineTo(visiblePoints.last().x, topPad + chartH)
                                close()
                            }
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(line.color.copy(alpha = 0.18f), line.color.copy(alpha = 0f)),
                                    startY = topPad,
                                    endY = topPad + chartH
                                )
                            )

                            // Line stroke
                            val linePath = Path().apply {
                                moveTo(visiblePoints.first().x, visiblePoints.first().y)
                                for (i in 1 until visiblePoints.size) {
                                    val cp1x = (visiblePoints[i - 1].x + visiblePoints[i].x) / 2f
                                    cubicTo(cp1x, visiblePoints[i - 1].y, cp1x, visiblePoints[i].y, visiblePoints[i].x, visiblePoints[i].y)
                                }
                            }
                            drawPath(
                                path = linePath,
                                color = line.color,
                                style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }

                        // Dot markers at each visible data point
                        visiblePoints.dropLast(1).forEach { pt ->
                            drawCircle(color = line.color, radius = 5f, center = pt)
                            drawCircle(color = Color.White, radius = 2.5f, center = pt)
                        }
                        // Leading dot (animated tip)
                        if (visiblePoints.isNotEmpty()) {
                            drawCircle(color = line.color, radius = 7f, center = visiblePoints.last())
                            drawCircle(color = Color.White, radius = 3.5f, center = visiblePoints.last())
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActionButtons(onViewDetailedReport: () -> Unit, onExportData: () -> Unit, animated: Boolean) {
    val colorScheme = MaterialTheme.colorScheme
    AnimatedVisibility(visible = animated, enter = fadeIn()) {
        Column(modifier = Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onViewDetailedReport,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colorScheme.primary)
            ) {
                Text("View Detailed Insights", fontWeight = FontWeight.ExtraBold)
            }
            OutlinedButton(
                onClick = onExportData,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Export PDF Report", fontWeight = FontWeight.Bold)
            }
        }
    }
}
