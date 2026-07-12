package com.example.corecare.ui.screens.heartrate

import com.example.corecare.data.models.*
import com.example.corecare.network.ApiClient
import com.example.corecare.camera.HeartRatePPGManager
import com.example.corecare.ui.screens.history.PremiumTrendChart
import com.example.corecare.ui.theme.LocalCoreCareColors
import android.util.Log

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.LifecycleOwner
import androidx.navigation.NavController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*

@Composable
fun HeartRateCheckScreen(
    navController: NavController,
    userId: Int
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme
    val coreCareColors = LocalCoreCareColors.current

    var showMeasurementDialog by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var currentBpm by remember { mutableIntStateOf(0) }
    var history by remember { mutableStateOf<List<HeartRateEntry>>(emptyList()) }
    var isLoadingHistory by remember { mutableStateOf(false) }
    var fingerDetected by remember { mutableStateOf(false) }
    var measurementStatus by remember { mutableStateOf("Waiting for finger...") }
    var showResultAnimation by remember { mutableStateOf(false) }

    var ppgManager by remember { mutableStateOf<HeartRatePPGManager?>(null) }

    // ── Animated pulse ─────────────────────────────────────────────────
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heartScale"
    )

    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heartAlpha"
    )

    // Rotating ring animation
    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ringRotation"
    )

    // Glow animation
    val glowSize by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    // Camera permission launcher
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            showMeasurementDialog = true
        } else {
            Toast.makeText(
                context,
                "Camera permission is required for heart rate measurement",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // Load History
    LaunchedEffect(userId) {
        if (userId > 0) {
            isLoadingHistory = true
            try {
                val response = ApiClient.apiService.getHeartRateHistory(userId)
                if (response.status == "success") {
                    history = response.data ?: response.records ?: emptyList()
                }
            } catch (e: Exception) {
                Log.e("HeartRateCheck", "Error fetching history", e)
            } finally {
                isLoadingHistory = false
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            ppgManager?.stopMeasurement()
            ppgManager = null
        }
    }

    // ── Theme-aware gradients ──────────────────────────────────────────
    val backgroundGradient = Brush.verticalGradient(
        colors = if (coreCareColors.isDark) {
            listOf(Color(0xFF0D0F14), Color(0xFF141720))
        } else {
            listOf(Color(0xFFF8FAFF), Color(0xFFF0F4FF))
        }
    )

    val heartGradient = Brush.radialGradient(
        colors = listOf(
            Color(0xFFFF3B5C),
            Color(0xFFFF1744),
            Color(0xFFD50032)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .background(backgroundGradient)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(bottom = 40.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(56.dp))

                // ── Animated Heart Rate Display ──────────────────────
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(300.dp)
                        .padding(16.dp)
                ) {
                    // Outer glow ring
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(glowSize)
                            .alpha(0.15f)
                    ) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFF1744),
                                    Color(0xFFFF1744).copy(alpha = 0f)
                                )
                            )
                        )
                    }

                    // Rotating dashed ring
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    ) {
                        rotate(ringRotation) {
                            val dashCount = 60
                            val radius = size.minDimension / 2 - 16f
                            for (i in 0 until dashCount) {
                                val angle = (i * 360f / dashCount) * (PI / 180).toFloat()
                                val dashAlpha = if (i % 3 == 0) 0.6f else 0.15f
                                val startR = radius - 4f
                                val endR = radius + 4f
                                drawLine(
                                    color = Color(0xFFFF3B5C).copy(alpha = dashAlpha),
                                    start = Offset(
                                        center.x + cos(angle) * startR,
                                        center.y + sin(angle) * startR
                                    ),
                                    end = Offset(
                                        center.x + cos(angle) * endR,
                                        center.y + sin(angle) * endR
                                    ),
                                    strokeWidth = 2.5f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }

                    // Static background ring
                    Canvas(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                        drawCircle(
                            color = Color(0xFFFF1744).copy(alpha = 0.08f),
                            style = Stroke(width = 6f)
                        )
                    }

                    // Progress arc (if measuring)
                    if (showResultAnimation || history.isNotEmpty()) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(
                                        Color(0xFFFF1744),
                                        Color(0xFFFF5252),
                                        Color(0xFFFF8A80),
                                        Color(0xFFFF1744)
                                    )
                                ),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 6f, cap = StrokeCap.Round)
                            )
                        }
                    }

                    // Heart Icon & BPM
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        // Animated heart
                        Box(contentAlignment = Alignment.Center) {
                            // Heart glow shadow
                            Icon(
                                Icons.Default.Favorite,
                                contentDescription = null,
                                tint = Color(0xFFFF1744).copy(alpha = 0.3f),
                                modifier = Modifier
                                    .size(68.dp)
                                    .scale(pulseScale * 1.3f)
                                    .blur(12.dp)
                            )
                            Icon(
                                Icons.Default.Favorite,
                                contentDescription = null,
                                tint = Color(0xFFFF1744),
                                modifier = Modifier
                                    .size(56.dp)
                                    .scale(pulseScale)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // BPM value with animation
                        val displayBpm = if (currentBpm > 0) currentBpm
                        else if (history.isNotEmpty()) history.first().bpm
                        else 0

                        AnimatedContent(
                            targetState = displayBpm,
                            transitionSpec = {
                                slideInVertically { -it } + fadeIn() togetherWith
                                        slideOutVertically { it } + fadeOut()
                            },
                            label = "bpmCounter"
                        ) { bpm ->
                            Text(
                                text = if (bpm > 0) "$bpm" else "--",
                                fontSize = 52.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colorScheme.onBackground
                            )
                        }

                        Text(
                            text = "BPM",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 3.sp,
                            color = colorScheme.onSurfaceVariant
                        )

                        // Status badge
                        if (displayBpm > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val (status, statusColor) = when {
                                displayBpm < 60 -> "Low" to Color(0xFF2196F3)
                                displayBpm > 100 -> "High" to Color(0xFFFF5252)
                                else -> "Normal" to Color(0xFF4CAF50)
                            }
                            Surface(
                                color = statusColor.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = status,
                                    color = statusColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(
                                        horizontal = 16.dp,
                                        vertical = 4.dp
                                    )
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Tap button to measure",
                    fontSize = 15.sp,
                    color = colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(24.dp))
            }

            item {
                // ── Animated Start Button ────────────────────────────
                val buttonScale by animateFloatAsState(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.5f),
                    label = "btnScale"
                )

                Button(
                    onClick = {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .width(280.dp)
                        .height(60.dp)
                        .scale(buttonScale)
                        .shadow(16.dp, RoundedCornerShape(30.dp)),
                    shape = RoundedCornerShape(30.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFFFF1744),
                                        Color(0xFFFF5252),
                                        Color(0xFFFF1744)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Favorite,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(22.dp)
                                    .scale(pulseScale)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                "New Measurement",
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(40.dp))
            }

            // ── History Section ──────────────────────────────────────
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(44.dp),
                            shape = CircleShape,
                            color = Color(0xFF2196F3).copy(alpha = 0.1f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Favorite,
                                    contentDescription = null,
                                    tint = Color(0xFF2196F3),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Heart Rate History",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onBackground
                            )
                            Text(
                                text = if (history.isNotEmpty()) {
                                    "${history.size} measurements • Latest: ${history.first().bpm} BPM"
                                } else {
                                    "No measurements yet"
                                },
                                fontSize = 12.sp,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Trend Chart
            item {
                val chartData = remember(history) {
                    if (history.isEmpty()) {
                        emptyList<DailyReadingRecord>()
                    } else {
                        history.map { entry ->
                            DailyReadingRecord(
                                date = entry.timestamp.split(" ")[0],
                                avgBpm = entry.bpm.toDouble()
                            )
                        }.reversed()
                    }
                }

                val minBpm = if (history.isNotEmpty()) history.minOf { it.bpm } else 0
                val maxBpm = if (history.isNotEmpty()) history.maxOf { it.bpm } else 0

                PremiumTrendChart(
                    title = "Heart Rate Trends",
                    subtitle = if (history.isNotEmpty()) "Range: $minBpm - $maxBpm BPM" else "No data to display",
                    readings = chartData,
                    valueSelectors = listOf { it.avgBpm.toFloat() },
                    lineColors = listOf(Color(0xFFFF5252)),
                    yAxisLabel = "BPM",
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .shadow(4.dp, RoundedCornerShape(16.dp))
                )
            }

            if (history.isNotEmpty()) {
                items(history) { record ->
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                        HistoryItem(record)
                    }
                }
            } else {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "New measurements will appear here",
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        // Back Button
        IconButton(
            onClick = { navController.popBackStack() },
            modifier = Modifier
                .padding(16.dp)
                .align(Alignment.TopStart)
        ) {
            Icon(
                Icons.Default.ArrowBack,
                contentDescription = "Back",
                tint = colorScheme.onBackground
            )
        }
    }

    // ── Measurement Dialog ───────────────────────────────────────────
    if (showMeasurementDialog) {
        MeasurementDialog(
            onDismiss = {
                showMeasurementDialog = false
                ppgManager?.stopMeasurement()
                ppgManager = null
                progress = 0f
                fingerDetected = false
                measurementStatus = "Waiting for finger..."
            },
            onMeasurementComplete = { bpm ->
                currentBpm = bpm
                showMeasurementDialog = false
                showResultAnimation = true
                ppgManager = null

                // Save to backend
                if (userId <= 0) {
                    Toast.makeText(
                        context,
                        "Error: User ID not found. Please log in again.",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    scope.launch {
                        try {
                            val response = ApiClient.apiService.storeHeartRate(
                                HeartRatePayload(userId = userId, bpm = bpm)
                            )
                            if (response.status == "success") {
                                Toast.makeText(
                                    context,
                                    "Heart rate saved!",
                                    Toast.LENGTH_SHORT
                                ).show()
                                // Refresh history
                                try {
                                    val historyResponse =
                                        ApiClient.apiService.getHeartRateHistory(userId)
                                    if (historyResponse.status == "success") {
                                        history = historyResponse.data
                                            ?: historyResponse.records ?: emptyList()
                                    }
                                } catch (_: Exception) {}
                            } else {
                                Toast.makeText(
                                    context,
                                    "Save failed: ${response.message ?: "Server error"}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        } catch (e: Exception) {
                            val errorDetail = when (e) {
                                is java.net.ConnectException -> "Server connection failed"
                                is java.net.SocketTimeoutException -> "Request timed out"
                                is kotlinx.coroutines.CancellationException -> "Save cancelled"
                                else -> e.localizedMessage ?: "Unknown error"
                            }
                            Toast.makeText(
                                context,
                                "Failed to save: $errorDetail",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            },
            userId = userId,
            lifecycleOwner = lifecycleOwner
        )
    }
}

// ═══════════════════════════════════════════════════════════════════════════
// MEASUREMENT DIALOG
// ═══════════════════════════════════════════════════════════════════════════

@Composable
fun MeasurementDialog(
    onDismiss: () -> Unit,
    onMeasurementComplete: (Int) -> Unit,
    userId: Int,
    lifecycleOwner: LifecycleOwner
) {
    val context = LocalContext.current
    var hasStarted by remember { mutableStateOf(false) }
    var showInstructions by remember { mutableStateOf(true) }
    var progress by remember { mutableFloatStateOf(0f) }
    var fingerDetected by remember { mutableStateOf(false) }
    var liveBpm by remember { mutableIntStateOf(0) }
    var measurementStatus by remember { mutableStateOf("Place finger on camera") }
    val previewView = remember { PreviewView(context) }
    var ppgManager by remember { mutableStateOf<HeartRatePPGManager?>(null) }

    // Animations
    val infiniteTransition = rememberInfiniteTransition(label = "dialog")

    val ringPulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (liveBpm > 0) (60000 / liveBpm) else 800,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ringPulse"
    )

    val waveOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave"
    )

    val breatheAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    DisposableEffect(Unit) {
        onDispose {
            ppgManager?.stopMeasurement()
            ppgManager = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // ── Main Content ───────────────────────────────────────────────────
            if (showInstructions) {
                InstructionsScreen(
                    onStart = { showInstructions = false }
                )
            } else {
                MeasurementContent(
                    previewView = previewView,
                    fingerDetected = fingerDetected,
                    liveBpm = liveBpm,
                    measurementStatus = measurementStatus,
                    progress = progress,
                    waveOffset = waveOffset,
                    ringPulse = ringPulse,
                    breatheAlpha = breatheAlpha,
                    onDismiss = onDismiss
                )
            }
        }
    }

    // Start measurement when instructions are dismissed
    LaunchedEffect(showInstructions) {
        if (!showInstructions && !hasStarted) {
            hasStarted = true
            ppgManager = HeartRatePPGManager(context, lifecycleOwner).apply {
                setProgressCallback { prog -> progress = prog }
                setFingerDetectionCallback { detected ->
                    fingerDetected = detected
                }
                setStatusUpdateCallback { status ->
                    measurementStatus = status
                }
                setLiveBPMCallback { bpm -> liveBpm = bpm }
                startMeasurement(
                    previewView = previewView,
                    onResult = { bpm -> onMeasurementComplete(bpm) },
                    onError = { error ->
                        Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun InstructionsScreen(onStart: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Favorite,
            contentDescription = null,
            tint = Color(0xFFFF1744),
            modifier = Modifier.size(80.dp)
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Text(
            text = "Ready to Measure?",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "For the most accurate results:",
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        InstructionItem("1. Sit down and relax for a moment")
        InstructionItem("2. Place your index finger over the back camera lens and flash")
        InstructionItem("3. Press lightly – too much pressure ruins accuracy")
        InstructionItem("4. Keep still and don't talk during measurement")
        
        Spacer(modifier = Modifier.height(48.dp))
        
        Button(
            onClick = onStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF1744))
        ) {
            Text("Start Measurement", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun InstructionItem(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "•",
            color = Color(0xFFFF1744),
            fontSize = 20.sp,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = text,
            color = Color.White,
            fontSize = 15.sp,
            lineHeight = 22.sp
        )
    }
}

@Composable
private fun MeasurementContent(
    previewView: PreviewView,
    fingerDetected: Boolean,
    liveBpm: Int,
    measurementStatus: String,
    progress: Float,
    waveOffset: Float,
    ringPulse: Float,
    breatheAlpha: Float,
    onDismiss: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Camera Preview (hidden behind overlay)
        AndroidView(
            factory = { previewView },
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.15f)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Heart Rate",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Measurement",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 14.sp
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            Color.White.copy(alpha = 0.1f),
                            CircleShape
                        )
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Center measurement area
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                // ECG Waveform
                if (fingerDetected) {
                    ECGWaveformView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .padding(horizontal = 20.dp),
                        waveOffset = waveOffset,
                        bpm = liveBpm
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Circular measurement indicator
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(200.dp)
                ) {
                    // Outer pulsing ring
                    if (fingerDetected) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .scale(ringPulse)
                                .alpha(breatheAlpha)
                        ) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFFFF1744).copy(alpha = 0.3f),
                                        Color(0xFFFF1744).copy(alpha = 0f)
                                    )
                                )
                            )
                        }
                    }

                    // Progress ring
                    Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        // Track
                        drawCircle(
                            color = Color.White.copy(alpha = 0.08f),
                            style = Stroke(width = 8f)
                        )
                        // Progress
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFFFF1744),
                                    Color(0xFFFF5252),
                                    Color(0xFFFF8A80),
                                    Color(0xFFFF1744)
                                )
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            style = Stroke(width = 8f, cap = StrokeCap.Round)
                        )
                    }

                    // Finger detection indicator
                    Surface(
                        modifier = Modifier.size(100.dp),
                        shape = CircleShape,
                        color = Color.Transparent
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    if (fingerDetected)
                                        Brush.radialGradient(
                                            colors = listOf(
                                                Color(0xFFFF1744).copy(alpha = 0.8f),
                                                Color(0xFFFF1744).copy(alpha = 0.4f)
                                            )
                                        )
                                    else
                                        Brush.radialGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.15f),
                                                Color.White.copy(alpha = 0.05f)
                                            )
                                        ),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Default.Favorite,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .scale(if (fingerDetected) ringPulse else 1f)
                                )
                                if (liveBpm > 0 && fingerDetected) {
                                    Text(
                                        text = "$liveBpm",
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Status text with animation
                AnimatedContent(
                    targetState = measurementStatus,
                    transitionSpec = {
                        fadeIn(tween(300)) togetherWith fadeOut(tween(300))
                    },
                    label = "status"
                ) { status ->
                    Text(
                        text = status,
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (!fingerDetected) {
                    Text(
                        text = "Cover camera lens and flash completely",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 13.sp
                    )
                } else if (liveBpm > 0) {
                    Text(
                        text = "Live: $liveBpm BPM",
                        color = Color(0xFFFF8A80),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Bottom progress
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${(progress * 100).toInt()}%",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Custom gradient progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White.copy(alpha = 0.1f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFFFF1744),
                                        Color(0xFFFF5252),
                                        Color(0xFFFF8A80)
                                    )
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (fingerDetected) "Keep your finger steady" else "Measurement paused - Place finger",
                    color = if (fingerDetected) Color.White.copy(alpha = 0.5f) else Color(0xFFFF5252),
                    fontSize = 12.sp,
                    fontWeight = if (fingerDetected) FontWeight.Normal else FontWeight.Bold
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
// ECG WAVEFORM (Realistic)
// ═══════════════════════════════════════════════════════════════════════════

@Composable
fun ECGWaveformView(
    modifier: Modifier = Modifier,
    waveOffset: Float,
    bpm: Int
) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val centerY = height / 2
        val segmentWidth = width / 100f

        // ECG-like waveform pattern (P-QRS-T complex)
        val path = Path()
        path.moveTo(0f, centerY)

        for (i in 0..100) {
            val x = i * segmentWidth
            val phase = (i.toFloat() / 100f + waveOffset) % 1f
            val cyclePos = (phase * 3f) % 1f  // 3 heartbeat cycles visible

            // Realistic ECG pattern
            val y = when {
                // P wave (small bump)
                cyclePos in 0.05f..0.12f -> {
                    val t = (cyclePos - 0.05f) / 0.07f
                    centerY - sin(t * PI.toFloat()) * 8f
                }
                // Q dip
                cyclePos in 0.18f..0.21f -> {
                    val t = (cyclePos - 0.18f) / 0.03f
                    centerY + sin(t * PI.toFloat()) * 6f
                }
                // R spike (sharp peak)
                cyclePos in 0.21f..0.26f -> {
                    val t = (cyclePos - 0.21f) / 0.05f
                    centerY - sin(t * PI.toFloat()) * height * 0.38f
                }
                // S dip
                cyclePos in 0.26f..0.30f -> {
                    val t = (cyclePos - 0.26f) / 0.04f
                    centerY + sin(t * PI.toFloat()) * 10f
                }
                // T wave (medium bump)
                cyclePos in 0.38f..0.50f -> {
                    val t = (cyclePos - 0.38f) / 0.12f
                    centerY - sin(t * PI.toFloat()) * 12f
                }
                // Baseline
                else -> centerY
            }

            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        // Glow effect
        drawPath(
            path = path,
            color = Color(0xFFFF1744).copy(alpha = 0.15f),
            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
        )

        // Main line
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFFFF1744).copy(alpha = 0.3f),
                    Color(0xFFFF1744),
                    Color(0xFFFF5252),
                    Color(0xFFFF1744).copy(alpha = 0.3f)
                )
            ),
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

// ═══════════════════════════════════════════════════════════════════════════
// HISTORY ITEM (Dark Mode Compatible)
// ═══════════════════════════════════════════════════════════════════════════

@Composable
fun HistoryItem(record: HeartRateEntry) {
    val colorScheme = MaterialTheme.colorScheme
    val coreCareColors = LocalCoreCareColors.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = coreCareColors.cardBackground)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape,
                    color = Color(0xFFFF5252).copy(alpha = 0.1f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFFF5252),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(
                        text = "${record.bpm} BPM",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = colorScheme.onBackground
                    )
                    Text(
                        text = record.recordedAt ?: record.timestamp,
                        fontSize = 13.sp,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }

            // Status Tag
            val (status, color) = when {
                record.bpm < 60 -> "Low" to Color(0xFF2196F3)
                record.bpm > 100 -> "High" to Color(0xFFFF5252)
                else -> "Normal" to Color(0xFF4CAF50)
            }

            Surface(
                color = color.copy(alpha = 0.1f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = status,
                    color = color,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
