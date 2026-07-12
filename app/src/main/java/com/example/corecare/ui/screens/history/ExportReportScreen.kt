package com.example.corecare.ui.screens.history

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.corecare.data.models.TimeFrame
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.corecare.data.models.CardiacRiskAssessment
import com.example.corecare.data.models.DailyReadingRecord
import com.example.corecare.data.models.ReportSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.corecare.network.ApiClient
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportReportScreen(
    userId: Int,
    initialTimeFrame: TimeFrame = TimeFrame.WEEKLY,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    var timeFrame by remember { mutableStateOf(initialTimeFrame) }
    var summary by remember { mutableStateOf<ReportSummary?>(null) }
    var dailyReadings by remember { mutableStateOf<List<DailyReadingRecord>>(emptyList()) }
    var riskAssessment by remember { mutableStateOf<CardiacRiskAssessment?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }

    LaunchedEffect(userId, timeFrame) {
        if (userId <= 0) {
            // Demo data fallback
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
                if (riskResponse.riskScore >= 0) {
                    riskAssessment = riskResponse
                }
            } catch (e: Exception) {}
            
        } catch (e: Exception) {
            android.util.Log.e("ExportReport", "Error fetching report", e)
        } finally {
            isLoading = false
        }
    }
    
    Scaffold(
        modifier = Modifier.statusBarsPadding(),
        topBar = {
            TopAppBar(
                title = { Text("Export Health Data", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color(0xFFF8F9FA)
    ) { padding ->
        if (isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Header Info
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Generate PDF Report",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF212529)
                )
                Text(
                    text = "Export your cardiac health data as a professional report that can be shared with your doctor.",
                    fontSize = 16.sp,
                    color = Color(0xFF6C757D),
                    textAlign = TextAlign.Center
                )
            }
            
            // Export Card (Premium)
            ExportOptionCard(
                title = "Professional PDF Report",
                description = "Comprehensive report optimized for healthcare professionals.",
                icon = Icons.Default.Description,
                color = Color(0xFF2196F3),
                isExporting = isExporting,
                onExport = {
                    isExporting = true
                    scope.launch {
                        val pdfFile = generateReportPdf(context, summary, dailyReadings, riskAssessment, timeFrame)
                        if (pdfFile != null) {
                            sharePdf(context, pdfFile)
                        }
                        isExporting = false
                    }
                }
            )
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // Preview Stats
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Report Content Inclusion", fontWeight = FontWeight.Bold, color = Color(0xFF212529))
                    ContentInclusionRow("Heart Rate Trends", true)
                    ContentInclusionRow("Blood Pressure Log", true)
                    ContentInclusionRow("Cardiac Risk Score", riskAssessment != null)
                    ContentInclusionRow("Medical Recommendations", riskAssessment != null)
                    ContentInclusionRow("Full Reading History", dailyReadings.isNotEmpty())
                }
            }
        }
    }
}
}

@Composable
fun ExportOptionCard(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    isExporting: Boolean,
    onExport: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color.White, color.copy(alpha = 0.02f), Color.White)
                    )
                )
                .padding(24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                // Glow Icon Container
                Box(contentAlignment = Alignment.Center) {
                    Surface(
                        shape = CircleShape,
                        color = color.copy(alpha = 0.05f),
                        modifier = Modifier.size(64.dp)
                    ) {}
                    Surface(
                        shape = CircleShape,
                        color = color,
                        modifier = Modifier
                            .size(48.dp)
                            .shadow(8.dp, CircleShape, spotColor = color)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                    }
                }
                
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF212529))
                    }
                    Text(description, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color(0xFF6C757D))
                }
                
                // Ready Status
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF4CAF50).copy(alpha = 0.1f),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF4CAF50)),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(16.dp))
                        }
                    }
                    Text("Ready", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4CAF50))
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Button(
                onClick = onExport,
                modifier = Modifier.fillMaxWidth(),
                enabled = !isExporting,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = color),
                contentPadding = PaddingValues(16.dp)
            ) {
                if (isExporting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Generating Report...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate & Share Report", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ContentInclusionRow(label: String, included: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(if (included) Color(0xFF2196F3) else Color(0xFFADB5BD), CircleShape)
            )
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFF495057))
        }
        Icon(
            imageVector = if (included) Icons.Default.CheckCircle else Icons.Default.RemoveCircleOutline,
            contentDescription = null,
            tint = if (included) Color(0xFF4CAF50) else Color(0xFFADB5BD),
            modifier = Modifier.size(18.dp)
        )
    }
}

// PDF Generation Logic
suspend fun generateReportPdf(
    context: Context,
    summary: ReportSummary?,
    dailyReadings: List<DailyReadingRecord>,
    riskAssessment: CardiacRiskAssessment?,
    timeFrame: TimeFrame
): File? = withContext(Dispatchers.IO) {
    try {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas
        
        // Colors
        val primaryBlue = android.graphics.Color.parseColor("#2196F3")
        val darkGrey = android.graphics.Color.parseColor("#212529")
        val lightGrey = android.graphics.Color.parseColor("#F8F9FA")
        val accentRed = android.graphics.Color.parseColor("#FF3B30")
        val accentPurple = android.graphics.Color.parseColor("#AF52DE")
        val textGrey = android.graphics.Color.parseColor("#6C757D")

        val paint = Paint()
        val titlePaint = Paint().apply {
            textSize = 28f
            isFakeBoldText = true
            color = android.graphics.Color.WHITE
        }
        val headerLabelPaint = Paint().apply {
            textSize = 10f
            color = android.graphics.Color.WHITE
            alpha = 200
        }
        val sectionTitlePaint = Paint().apply {
            textSize = 16f
            isFakeBoldText = true
            color = primaryBlue
        }
        val subTitlePaint = Paint().apply {
            textSize = 12f
            color = textGrey
        }
        val contentPaint = Paint().apply {
            textSize = 12f
            color = darkGrey
        }
        val boldContentPaint = Paint().apply {
            textSize = 12f
            isFakeBoldText = true
            color = darkGrey
        }
        val tableHeaderPaint = Paint().apply {
            textSize = 11f
            isFakeBoldText = true
            color = textGrey
        }
        
        var yPos = 0f
        
        // Branded Header Bar
        paint.color = primaryBlue
        canvas.drawRect(0f, 0f, 595f, 120f, paint)
        
        canvas.drawText("CoreCare Intelligence", 40f, 60f, titlePaint)
        canvas.drawText("PROFESSIONAL CARDIAC HEALTH REPORT", 40f, 85f, headerLabelPaint)
        
        // Right side info in header
        val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())
        headerLabelPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("GENERATED ON", 555f, 50f, headerLabelPaint)
        titlePaint.textSize = 16f
        titlePaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(dateStr, 555f, 75f, titlePaint)
        
        // Reset alignment
        headerLabelPaint.textAlign = Paint.Align.LEFT
        titlePaint.textAlign = Paint.Align.LEFT
        
        yPos = 160f
        
        // Report Scope
        canvas.drawText("REPORT SCOPE: ${timeFrame.displayName.uppercase()}", 40f, yPos, subTitlePaint)
        yPos += 40f
        
        // Health Summary Section
        canvas.drawText("VITAL SIGNS SUMMARY", 40f, yPos, sectionTitlePaint)
        yPos += 15f
        paint.color = primaryBlue
        paint.strokeWidth = 2f
        canvas.drawLine(40f, yPos, 80f, yPos, paint)
        yPos += 35f
        
        summary?.let {
            // Metrics in a grid-like layout
            drawMetricBox(canvas, "AVG HEART RATE", "${it.avgBpm.toInt()}", "BPM", 40f, yPos, accentRed)
            drawMetricBox(canvas, "BLOOD PRESSURE", "${it.avgBpSystolic}/${it.avgBpDiastolic}", "mmHg", 220f, yPos, accentPurple)
            drawMetricBox(canvas, "HEART VARIABILITY", "${it.avgHrv?.toInt() ?: "--"}", "ms", 400f, yPos, primaryBlue)
            
            yPos += 80f
        }
        
        // Risk Assessment Section
        riskAssessment?.let {
            canvas.drawText("CARDIAC STABILITY ANALYSIS", 40f, yPos, sectionTitlePaint)
            yPos += 15f
            paint.color = primaryBlue
            canvas.drawLine(40f, yPos, 80f, yPos, paint)
            yPos += 35f
            
            val riskColor = when(it.riskLevel.lowercase()) {
                "low" -> android.graphics.Color.parseColor("#34C759")
                "moderate" -> android.graphics.Color.parseColor("#FF9500")
                "high" -> accentRed
                else -> textGrey
            }
            
            // Risk Card shadow/background
            paint.color = lightGrey
            canvas.drawRoundRect(40f, yPos, 555f, yPos + 100f, 15f, 15f, paint)
            
            val riskLabelPaint = Paint().apply {
                textSize = 14f
                isFakeBoldText = true
                color = riskColor
            }
            
            canvas.drawText("HEALTH RISK LEVEL: ${it.riskLevel.uppercase()}", 65f, yPos + 40f, riskLabelPaint)
            canvas.drawText("STABILITY SCORE: ${it.riskScore}%", 65f, yPos + 65f, boldContentPaint)
            
            // Draw a small status indicator circle
            paint.color = riskColor
            canvas.drawCircle(380f, yPos + 48f, 12f, paint)
            
            yPos += 130f
        }
        
        // Daily Readings Table
        canvas.drawText("DETAILED MEASUREMENT LOG", 40f, yPos, sectionTitlePaint)
        yPos += 15f
        paint.color = primaryBlue
        canvas.drawLine(40f, yPos, 80f, yPos, paint)
        yPos += 35f
        
        // Table Header
        paint.color = lightGrey
        canvas.drawRect(40f, yPos - 20f, 555f, yPos + 15f, paint)
        
        canvas.drawText("DATE", 60f, yPos, tableHeaderPaint)
        canvas.drawText("HEART RATE", 220f, yPos, tableHeaderPaint)
        canvas.drawText("BLOOD PRESSURE", 400f, yPos, tableHeaderPaint)
        yPos += 35f
        
        // Rows with alternating background
        dailyReadings.take(12).forEachIndexed { index, reading ->
            if (index % 2 == 1) {
                paint.color = Color(0xFFFBFBFC).toArgb()
                canvas.drawRect(40f, yPos - 22f, 555f, yPos + 12f, paint)
            }
            
            canvas.drawText(reading.date, 60f, yPos, contentPaint)
            canvas.drawText("${reading.avgBpm.toInt()} BPM", 220f, yPos, boldContentPaint)
            canvas.drawText("${reading.avgSystolic}/${reading.avgDiastolic} mmHg", 400f, yPos, contentPaint)
            
            yPos += 32f
            if (yPos > 780) return@forEachIndexed
        }
        
        // Professional Footer
        paint.color = lightGrey
        canvas.drawRect(0f, 810f, 595f, 842f, paint)
        subTitlePaint.textSize = 9f
        subTitlePaint.textAlign = Paint.Align.CENTER
        canvas.drawText("CONFIDENTIAL HEALTH RECORD • CoreCare App • Not a substitute for professional medical advice", 297f, 830f, subTitlePaint)
        
        pdfDocument.finishPage(page)
        
        val fileName = "CoreCare_${timeFrame.name}_Report_${System.currentTimeMillis()}.pdf"
        val file = File(context.cacheDir, fileName)
        val outputStream = FileOutputStream(file)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
        
        file
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

private fun drawMetricBox(canvas: Canvas, label: String, value: String, unit: String, x: Float, y: Float, color: Int) {
    val labelPaint = Paint().apply {
        textSize = 9f
        isFakeBoldText = true
        this.color = android.graphics.Color.parseColor("#6C757D")
    }
    val valuePaint = Paint().apply {
        textSize = 20f
        isFakeBoldText = true
        this.color = android.graphics.Color.BLACK
    }
    val unitPaint = Paint().apply {
        textSize = 10f
        isFakeBoldText = true
        this.color = color
    }
    
    canvas.drawText(label, x, y, labelPaint)
    canvas.drawText(value, x, y + 25f, valuePaint)
    canvas.drawText(unit, x, y + 42f, unitPaint)
}

fun sharePdf(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share Health Report"))
}

@Composable
fun rememberCoroutineScopeWrapper() = rememberCoroutineScope()
