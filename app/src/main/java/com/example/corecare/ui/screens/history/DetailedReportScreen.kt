package com.example.corecare.ui.screens.history

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.corecare.data.models.TimeFrame
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.corecare.network.ApiClient
import kotlinx.coroutines.launch
import com.example.corecare.data.models.CardiacRiskAssessment
import com.example.corecare.data.models.DailyReadingRecord
import com.example.corecare.data.models.ReportSummary
import com.example.corecare.ui.theme.LocalCoreCareColors
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailedReportScreen(
    userId: Int,
    initialTimeFrame: TimeFrame = TimeFrame.WEEKLY,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val coreCareColors = LocalCoreCareColors.current
    
    var timeFrame by remember { mutableStateOf(initialTimeFrame) }
    var summary by remember { mutableStateOf<ReportSummary?>(null) }
    var dailyReadings by remember { mutableStateOf<List<DailyReadingRecord>>(emptyList()) }
    var riskAssessment by remember { mutableStateOf<CardiacRiskAssessment?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(userId, timeFrame) {
        if (userId <= 0) {
            summary = ReportSummary(avgBpm = 72.5, minBpm = 58, maxBpm = 98, avgBpSystolic = 118, avgBpDiastolic = 76, avgHrv = 45.0, restingHeartRate = 62.0, recoveryHeartRate = 85.0)
            dailyReadings = listOf(DailyReadingRecord("Mon", 70.0, 115, 75, 5, 42.0), DailyReadingRecord("Tue", 72.0, 118, 76, 4, 44.0))
            riskAssessment = CardiacRiskAssessment(riskScore = 15, riskLevel = "Low", factors = listOf("Normal HRV"), recommendations = listOf("Good job"))
            isLoading = false
            return@LaunchedEffect
        }

        isLoading = true
        try {
            val reportResponse = when (timeFrame) {
                TimeFrame.DAILY -> ApiClient.apiService.getDailyReport(userId)
                TimeFrame.WEEKLY -> ApiClient.apiService.getWeeklyReport(userId)
                TimeFrame.MONTHLY -> ApiClient.apiService.getMonthlyReport(userId)
            }
            if (reportResponse.status == "success") {
                summary = reportResponse.summary
                dailyReadings = reportResponse.dailyReadings ?: emptyList()
            }
            
            try {
                val riskResponse = ApiClient.apiService.getRiskAssessment(userId)
                if (riskResponse.riskScore >= 0) riskAssessment = riskResponse
            } catch (e: Exception) {}
            
        } catch (e: Exception) {
            android.util.Log.e("DetailedReport", "Error fetching report", e)
        } finally {
            isLoading = false
        }
    }
    
    Scaffold(
        modifier = Modifier.statusBarsPadding(),
        topBar = {
            TopAppBar(
                title = { Text("Health Dossier", fontWeight = FontWeight.Black) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = colorScheme.onBackground
                )
            )
        },
        containerColor = Color.Transparent
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (coreCareColors.isDark) {
                            listOf(Color(0xFF0D0F14), Color(0xFF141824))
                        } else {
                            listOf(Color(0xFFF9FAFF), Color(0xFFF0F4FF))
                        }
                    )
                )
                .padding(padding)
        ) {
            if (isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colorScheme.primary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // Header
                    item {
                        Column {
                            Text(
                                text = "${timeFrame.displayName} Report",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Black,
                                color = colorScheme.onBackground
                            )
                            Text(
                                text = "Period: ${timeFrame.displayName} • Updated ${getCurrentDate()}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider(modifier = Modifier.padding(top = 16.dp), color = colorScheme.outlineVariant)
                        }
                    }
                    
                    item { AboutRiskCard(context) }
                    
                    summary?.let { s ->
                        item {
                            ReportSection(title = "Clinical Summary") {
                                MetricSummaryCard(s)
                            }
                        }
                    }
                    
                    riskAssessment?.let { risk ->
                        item {
                            ReportSection(title = "Cardiac Risk") {
                                DetailedRiskCard(risk)
                            }
                        }
                    }
                    
                    if (dailyReadings.isNotEmpty()) {
                        item {
                            Text(
                                text = "Reading Timeline",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onBackground
                            )
                        }
                        
                        items(dailyReadings) { reading ->
                            DailyReadingReportRow(reading)
                        }
                    }
                    
                    item { MedicalDisclaimer() }
                }
            }
        }
    }
}

@Composable
fun AboutRiskCard(context: Context) {
    val coreCareColors = LocalCoreCareColors.current
    val colorScheme = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = coreCareColors.cardBackground.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, contentDescription = null, tint = colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("Risk Methodology", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colorScheme.onBackground)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Our risk engine utilizes clinical markers based on the Framingham Heart Study to project cardiovascular health status.",
                fontSize = 13.sp,
                color = colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.framinghamheartstudy.org/fhs-risk-functions/cardiovascular-disease-10-year-risk/"))
                    context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colorScheme.primary.copy(alpha = 0.15f), contentColor = colorScheme.primary)
            ) {
                Text("Examine Research Foundation", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun MetricSummaryCard(summary: ReportSummary) {
    val coreCareColors = LocalCoreCareColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = coreCareColors.cardBackground)
    ) {
        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            MetricRow("Avg. Heart Rate", "${summary.avgBpm.toInt()} BPM", getHeartRateStatus(summary.avgBpm))
            MetricRow("Avg. Blood Pressure", "${summary.avgBpSystolic}/${summary.avgBpDiastolic}", getBPStatus(summary.avgBpSystolic, summary.avgBpDiastolic))
            summary.avgHrv?.let { MetricRow("Avg. HRV Index", "${it.toInt()} ms", getHRVStatus(it)) }
            summary.restingHeartRate?.let { MetricRow("Resting BPM", "${it.toInt()} BPM", getRestingHRStatus(it)) }
        }
    }
}

@Composable
fun MetricRow(title: String, value: String, status: String) {
    val colorScheme = MaterialTheme.colorScheme
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colorScheme.primary)
                Text(status, fontSize = 12.sp, color = colorScheme.onSurfaceVariant)
            }
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Black, color = colorScheme.onBackground)
        }
        HorizontalDivider(modifier = Modifier.padding(top = 12.dp), color = colorScheme.outlineVariant)
    }
}

@Composable
fun DetailedRiskCard(risk: CardiacRiskAssessment) {
    val coreCareColors = LocalCoreCareColors.current
    val colorScheme = MaterialTheme.colorScheme
    val riskColor = getRiskColor(risk.riskLevel)
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = coreCareColors.cardBackground)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Health Risk Level", fontWeight = FontWeight.Bold, color = colorScheme.onBackground)
                Surface(color = riskColor.copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp)) {
                    Text(risk.riskLevel.uppercase(), color = riskColor, fontWeight = FontWeight.Black, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            if (risk.factors.isNotEmpty()) {
                Text("Markers of Interest", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colorScheme.onBackground)
                risk.factors.forEach { factor ->
                    Row(modifier = Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(6.dp).background(riskColor, CircleShape))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(factor, fontSize = 13.sp, color = colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun DailyReadingReportRow(reading: DailyReadingRecord) {
    val coreCareColors = LocalCoreCareColors.current
    val colorScheme = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = coreCareColors.cardBackground)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(formatDateDisplay(reading.date), fontWeight = FontWeight.Black, fontSize = 16.sp, color = colorScheme.primary)
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Heart Rate", fontSize = 11.sp, color = colorScheme.onSurfaceVariant)
                    Text("${reading.avgBpm.toInt()} BPM", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFF3B30))
                }
                Column {
                    Text("Blood Pressure", fontSize = 11.sp, color = colorScheme.onSurfaceVariant)
                    Text("${reading.avgSystolic}/${reading.avgDiastolic}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFFAF52DE))
                }
                Column {
                    Text("Records", fontSize = 11.sp, color = colorScheme.onSurfaceVariant)
                    Text("${reading.measurementCount}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = colorScheme.onBackground)
                }
            }
        }
    }
}

private fun formatDateDisplay(dateString: String): String {
    return try {
        val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val outputFormat = SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault())
        val date = inputFormat.parse(dateString)
        if (date != null) outputFormat.format(date) else dateString
    } catch (e: Exception) {
        dateString
    }
}

@Composable
fun MedicalDisclaimer() {
    val colorScheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "Regulatory Notice: This report provides high-level diagnostics based on physiological sensors and should not be used as a primary clinical diagnostic. Please consult medical professionals for health evaluations.",
            fontSize = 11.sp, textAlign = TextAlign.Center, color = colorScheme.onSurfaceVariant.copy(alpha = 0.6f), lineHeight = 16.sp
        )
    }
}

@Composable
fun ReportSection(title: String, content: @Composable () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colorScheme.onBackground)
        content()
    }
}

private fun getCurrentDate(): String = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())

private fun getHeartRateStatus(bpm: Double): String = when {
    bpm == 0.0 -> "Insufficient Data"
    bpm < 60 -> "Below Normal"
    bpm <= 100 -> "Normal Range"
    else -> "Above Normal"
}

private fun getBPStatus(sys: Int, dia: Int): String = when {
    sys == 0 && dia == 0 -> "Insufficient Data"
    sys < 120 && dia < 80 -> "Optimal"
    sys < 130 && dia < 80 -> "Elevated"
    sys < 140 || dia < 90 -> "Stage 1 Hypertension"
    else -> "Stage 2 Hypertension"
}

private fun getHRVStatus(hrv: Double): String = when {
    hrv < 20 -> "Review Required"
    hrv <= 60 -> "Nominal"
    else -> "Optimal"
}

private fun getRestingHRStatus(hr: Double): String = when {
    hr < 60 -> "Highly Conditioned"
    hr <= 80 -> "Nominal"
    else -> "Elevated"
}

private fun getRiskColor(level: String): Color = when (level.lowercase()) {
    "low" -> Color(0xFF34C759)
    "moderate" -> Color(0xFFFF9500)
    "high", "very high" -> Color(0xFFFF3B30)
    else -> Color.Gray
}
