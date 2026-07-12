package com.example.corecare.ui.screens.weight

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.corecare.data.UserManager
import com.example.corecare.data.models.*
import com.example.corecare.network.ApiClient
import com.example.corecare.ui.theme.LocalCoreCareColors
import android.util.Log
import kotlinx.coroutines.launch

// ─── Data ─────────────────────────────────────────────────────────────────────
data class WeightSuggestion(
    val title: String,
    val description: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val color: Color
)

// ─── Main Screen ───────────────────────────────────────────────────────────────
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun WeightScreen(navController: NavController) {
    val context        = LocalContext.current
    val scope          = rememberCoroutineScope()
    val userManager    = UserManager.getInstance(context)
    val userId         by userManager.userIdFlow.collectAsState(initial = 0)

    // ── State ────────────────────────────────────────────────────────────────
    var weightText     by remember { mutableStateOf("") }
    var heightText     by remember { mutableStateOf("") }
    var weightError    by remember { mutableStateOf(false) }
    var heightError    by remember { mutableStateOf(false) }
    var bmi            by remember { mutableStateOf<Double?>(null) }
    var bmiCategory    by remember { mutableStateOf("") }
    var isLoading      by remember { mutableStateOf(false) }
    var dataSaved      by remember { mutableStateOf(false) }
    var showSuggestions by remember { mutableStateOf(false) }

    // ── Entry animation ──────────────────────────────────────────────────────
    var animateCards   by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateCards = true }

    // Pulsing dot animation
    val infiniteTrans  = rememberInfiniteTransition(label = "pulse")
    val pulseScale     by infiniteTrans.animateFloat(
        1f, 1.4f,
        infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dot"
    )
    // Floating blobs
    val blobOffset by infiniteTrans.animateFloat(
        0f, 30f,
        infiniteRepeatable(tween(4000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "blob"
    )

    // ── Fetch saved data ─────────────────────────────────────────────────────
    LaunchedEffect(userId) {
        if (userId != null && userId!! > 0) {
            try {
                val resp = ApiClient.apiService.getLatestWeight(userId!!)
                if (resp.status == "success" && resp.data != null) {
                    weightText = resp.data.weight.toString()
                    heightText = resp.data.height.toString()
                    val w = resp.data.weight ?: 0.0
                    val h = (resp.data.height ?: 0.1).let { if (it == 0.0) 0.1 else it }
                    val hm = h / 100.0
                    val calc = w / (hm * hm)
                    bmi = calc
                    bmiCategory = categorizeBMI(calc)
                    dataSaved = true
                    showSuggestions = true
                }
            } catch (e: Exception) {
                Log.e("WeightScreen", "Error fetching weight", e)
            }
        }
    }

    // ── Logic functions ──────────────────────────────────────────────────────
    fun validateAndCalculate(): Boolean {
        val w = weightText.toDoubleOrNull()
        val h = heightText.toDoubleOrNull()
        
        weightError = w == null || w < 20.0 || w > 300.0
        heightError = h == null || h < 50.0 || h > 250.0
        
        if (weightError || heightError) return false
        
        val hm = h!! / 100.0
        val calc = w!! / (hm * hm)
        bmi = calc
        bmiCategory = categorizeBMI(calc)
        return true
    }

    fun saveWeight() {
        if (userId == 0 || userId == null) return
        if (!validateAndCalculate()) return
        val w = weightText.toDoubleOrNull() ?: return
        val h = heightText.toDoubleOrNull() ?: return
        scope.launch {
            isLoading = true
            try {
                val resp = ApiClient.apiService.storeWeight(
                    WeightPayload(userId = userId ?: 0, weight = w, height = h, bmi = bmi ?: 0.0)
                )
                if (resp.status == "success") {
                    dataSaved = true
                    showSuggestions = true
                    Toast.makeText(context, "Health data saved successfully!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Sync failed: ${resp.message}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("WeightScreen", "API Error", e)
                Toast.makeText(context, "Connection error", Toast.LENGTH_SHORT).show()
            } finally {
                isLoading = false
            }
        }
    }

    fun resetForm() {
        dataSaved = false
        showSuggestions = false
        bmi = null
        bmiCategory = ""
        weightText = ""
        heightText = ""
        weightError = false
        heightError = false
    }

    // ── UI ───────────────────────────────────────────────────────────────────
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Background: white → light red/pink gradient
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White,
                            Color(0xFFFF3B30).copy(0.07f),
                            Color(0xFFFF2D55).copy(0.05f),
                            Color(0xFFFF9500).copy(0.03f),
                            Color.White.copy(0.9f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(1200f, 2400f)
                    )
                )
        )

        // Floating radial blobs
        Box(
            modifier = Modifier
                .size(300.dp)
                .offset(x = (-60).dp, y = (-60).dp + blobOffset.dp)
                .blur(80.dp)
                .background(
                    Brush.radialGradient(listOf(Color(0xFFFF3B30).copy(0.12f), Color.Transparent)),
                    CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(220.dp)
                .align(Alignment.TopEnd)
                .offset(x = 40.dp, y = (100).dp + (-blobOffset).dp)
                .blur(80.dp)
                .background(
                    Brush.radialGradient(listOf(Color(0xFFFF2D55).copy(0.09f), Color.Transparent)),
                    CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(250.dp)
                .align(Alignment.BottomStart)
                .offset(x = (-40).dp, y = (-blobOffset).dp)
                .blur(80.dp)
                .background(
                    Brush.radialGradient(listOf(Color(0xFFFF9500).copy(0.07f), Color.Transparent)),
                    CircleShape
                )
        )

        // Content
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // ── Header ───────────────────────────────────────────────────────
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(top = 16.dp)
                ) {
                    // Back button
                    Surface(
                        onClick = { navController.popBackStack() },
                        shape = CircleShape,
                        color = Color.White.copy(0.75f),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .size(50.dp)
                            .align(Alignment.CenterStart)
                            .border(1.dp, Color.White.copy(0.6f), CircleShape)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.ArrowBack, null,
                                tint = Color(0xFF1C1C1E),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Centre title
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Text(
                            "Health Metrics",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            style = androidx.compose.ui.text.TextStyle(
                                brush = Brush.horizontalGradient(
                                    listOf(Color(0xFFFF3B30), Color(0xFFFF2D55), Color(0xFFFF9500))
                                )
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .scale(pulseScale)
                                    .clip(CircleShape)
                                    .background(if (dataSaved) Color(0xFF34C759) else Color(0xFFFF9500))
                            )
                            Text(
                                if (dataSaved) "Data saved successfully" else "Track your wellness journey",
                                fontSize = 12.sp,
                                color = if (dataSaved) Color(0xFF34C759) else Color(0xFF8E8E93),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Reset button (visible after save)
                    AnimatedVisibility(
                        visible = dataSaved,
                        modifier = Modifier.align(Alignment.CenterEnd),
                        enter = scaleIn() + fadeIn(),
                        exit = scaleOut() + fadeOut()
                    ) {
                        Surface(
                            onClick = { resetForm() },
                            shape = CircleShape,
                            color = Color.White.copy(0.75f),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .size(44.dp)
                                .border(1.dp, Color.White.copy(0.6f), CircleShape)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Refresh, null, tint = Color(0xFF007AFF), modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }

            // ── Glass Input Card ─────────────────────────────────────────────
            item {
                val cardScale by animateFloatAsState(
                    if (animateCards) 1f else 0.9f,
                    animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow),
                    label = "cardScale"
                )
                val cardAlpha by animateFloatAsState(
                    if (animateCards) 1f else 0f,
                    animationSpec = tween(600, delayMillis = 200),
                    label = "cardAlpha"
                )

                Box(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .scale(cardScale)
                        .alpha(cardAlpha)
                ) {
                    // Card glass bg
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(16.dp, RoundedCornerShape(32.dp), ambientColor = Color(0xFFFF3B30).copy(0.12f))
                            .clip(RoundedCornerShape(32.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color.White.copy(0.92f), Color.White.copy(0.75f))
                                )
                            )
                            .border(
                                1.5.dp,
                                Brush.linearGradient(
                                    listOf(Color.White.copy(0.9f), Color.Transparent, Color(0xFFFF3B30).copy(0.2f))
                                ),
                                RoundedCornerShape(32.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            // Weight field
                            WeightInputField(
                                label = "Weight",
                                subtitle = "Enter your current weight",
                                value = weightText,
                                onValueChange = { weightText = it; weightError = false },
                                unit = "kg",
                                hasError = weightError,
                                icon = Icons.Default.FitnessCenter,
                                enabled = !dataSaved
                            )

                            // Height field
                            WeightInputField(
                                label = "Height",
                                subtitle = "Enter your current height",
                                value = heightText,
                                onValueChange = { heightText = it; heightError = false },
                                unit = "cm",
                                hasError = heightError,
                                icon = Icons.Default.Height,
                                enabled = !dataSaved
                            )

                            // Calculate & Save button
                            Box(modifier = Modifier.fillMaxWidth().height(60.dp)) {
                                // 3D shadow
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .offset(x = 2.dp, y = 6.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(
                                            if (dataSaved)
                                                Brush.linearGradient(listOf(Color(0xFF34C759).copy(0.35f), Color(0xFF30D158).copy(0.35f)))
                                            else
                                                Brush.linearGradient(listOf(Color(0xFFFF3B30).copy(0.35f), Color(0xFFFF2D55).copy(0.35f)))
                                        )
                                )
                                // Main button
                                Button(
                                    onClick = { if (!dataSaved) saveWeight() },
                                    enabled = !isLoading,
                                    modifier = Modifier.fillMaxSize(),
                                    shape = RoundedCornerShape(20.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.Transparent,
                                        disabledContainerColor = Color.Transparent
                                    ),
                                    contentPadding = PaddingValues(0.dp),
                                    elevation = ButtonDefaults.buttonElevation(0.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                if (dataSaved)
                                                    Brush.linearGradient(listOf(Color(0xFF34C759), Color(0xFF30D158)))
                                                else
                                                    Brush.linearGradient(listOf(Color(0xFFFF3B30), Color(0xFFFF2D55), Color(0xFFFF9500), Color(0xFFFF3B30)))
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                                        } else {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    if (dataSaved) Icons.Default.CheckCircle else Icons.Default.Favorite,
                                                    null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Text(
                                                    if (dataSaved) "Data Saved Successfully!" else "Calculate BMI & Save",
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── Holographic BMI Card ─────────────────────────────────────────
            item {
                AnimatedVisibility(
                    visible = bmi != null,
                    enter = scaleIn(spring(Spring.DampingRatioMediumBouncy)) + fadeIn(),
                    exit = scaleOut() + fadeOut()
                ) {
                    bmi?.let { bmiValue ->
                        HolographicBMICard(bmi = bmiValue, category = bmiCategory)
                    }
                }
            }

            // ── Suggestions Panel ────────────────────────────────────────────
            if (showSuggestions && bmi != null) {
                item {
                    val panelScale by animateFloatAsState(
                        if (showSuggestions) 1f else 0.8f,
                        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
                        label = "panel"
                    )
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .scale(panelScale)
                            .alpha(if (showSuggestions) 1f else 0f)
                            .clip(RoundedCornerShape(32.dp))
                            .background(Color.White.copy(0.6f))
                            .border(
                                1.5.dp,
                                Brush.linearGradient(listOf(Color.White.copy(0.8f), Color.Transparent, Color(0xFF007AFF).copy(0.2f))),
                                RoundedCornerShape(32.dp)
                            )
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Section header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(listOf(Color(0xFFFF9500).copy(0.2f), Color.Transparent))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Psychology, null, tint = Color(0xFFFF9500), modifier = Modifier.size(26.dp))
                            }
                            Column {
                                Text("Health Insights", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color(0xFF1C1C1E))
                                Text("Personalised recommendations", fontSize = 13.sp, color = Color(0xFF8E8E93), fontWeight = FontWeight.Medium)
                            }
                        }

                        // Suggestion cards
                        val suggestions = getSuggestions(bmiCategory)
                        suggestions.forEachIndexed { idx, s ->
                            val delayMs = idx * 80
                            val sScale by animateFloatAsState(
                                if (showSuggestions) 1f else 0.9f,
                                spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
                                label = "s$idx"
                            )
                            ModernSuggestionCard(suggestion = s, modifier = Modifier.scale(sScale))
                        }
                    }
                }
            }
        }

        // Loading overlay
        AnimatedVisibility(
            visible = isLoading,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            WeightLoadingOverlay()
        }
    }
}

// ─── Neumorphic Input Field ────────────────────────────────────────────────────
@Composable
fun WeightInputField(
    label: String,
    subtitle: String,
    value: String,
    onValueChange: (String) -> Unit,
    unit: String,
    hasError: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Row label with icon badge
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(6.dp, CircleShape, ambientColor = Color(0xFFFF3B30).copy(0.15f))
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.dp, Color(0xFFFF3B30).copy(0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon, null,
                    tint = Color(0xFFFF3B30),
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(label, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1C1C1E))
                Text(subtitle, fontSize = 12.sp, color = Color(0xFF8E8E93), fontWeight = FontWeight.Medium)
            }
        }

        // Neumorphic text field box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    4.dp, RoundedCornerShape(20.dp),
                    ambientColor = Color.Black.copy(0.06f)
                )
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .border(
                    if (hasError) 2.dp else 1.dp,
                    if (hasError)
                        Brush.horizontalGradient(listOf(Color(0xFFFF3B30), Color(0xFFFF2D55)))
                    else
                        Brush.linearGradient(listOf(Color.White.copy(0.6f), Color(0xFFE5E5EA).copy(0.5f))),
                    RoundedCornerShape(20.dp)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.foundation.text.BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) Color(0xFF1C1C1E) else Color(0xFF8E8E93)
                    ),
                    decorationBox = { inner ->
                        if (value.isEmpty()) {
                            Text("0.0", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFC7C7CC))
                        }
                        inner()
                    }
                )

                // Unit chip
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF2F2F7))
                        .border(0.5.dp, Color(0xFFE5E5EA), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(unit, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8E8E93))
                }
            }
        }

        // Error message
        AnimatedVisibility(visible = hasError, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFF3B30).copy(0.1f))
                    .border(1.dp, Color(0xFFFF3B30).copy(0.3f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.Warning, null, tint = Color(0xFFFF3B30), modifier = Modifier.size(16.dp))
                Text("Please enter a valid $label", fontSize = 13.sp, color = Color(0xFFFF3B30), fontWeight = FontWeight.Medium)
            }
        }
    }
}

// ─── Holographic BMI Card ──────────────────────────────────────────────────────
@Composable
fun HolographicBMICard(bmi: Double, category: String) {
    val catColor = when {
        bmi < 18.5 -> Color(0xFF5AC8FA)
        bmi < 25   -> Color(0xFF34C759)
        bmi < 30   -> Color(0xFFFF9500)
        else       -> Color(0xFFFF3B30)
    }
    val arcProgress by animateFloatAsState(
        (bmi / 40.0).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(1500, delayMillis = 400, easing = FastOutSlowInEasing),
        label = "arc"
    )

    Box(
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .shadow(16.dp, RoundedCornerShape(24.dp), ambientColor = Color(0xFF7B2FBE).copy(0.25f))
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF1C1C1E), Color(0xFF2C1654), Color(0xFF1A237E), Color(0xFF1C1C1E))
                )
            )
            .border(
                2.dp,
                Brush.horizontalGradient(
                    listOf(Color(0xFF00E5FF).copy(0.8f), Color(0xFF7B2FBE).copy(0.8f), Color(0xFFFF2D55).copy(0.8f))
                ),
                RoundedCornerShape(24.dp)
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: text info
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                Text(
                    "BMI ANALYSIS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF00E5FF),
                    letterSpacing = 2.sp
                )
                Text(
                    String.format("%.1f", bmi),
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Black,
                    style = androidx.compose.ui.text.TextStyle(
                        brush = Brush.linearGradient(listOf(Color(0xFF00E5FF), Color(0xFF7B2FBE)))
                    )
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(catColor.copy(0.2f))
                        .border(1.dp, catColor, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        category.uppercase(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = catColor,
                        letterSpacing = 1.sp
                    )
                }
            }

            // Right: arc ring
            Box(modifier = Modifier.size(110.dp), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 10.dp.toPx()
                    val inset = strokeW / 2
                    val arcSz = Size(size.width - strokeW, size.height - strokeW)
                    val tl = Offset(inset, inset)

                    // Track
                    drawArc(
                        color = Color.White.copy(0.15f),
                        startAngle = -90f, sweepAngle = 360f, useCenter = false,
                        topLeft = tl, size = arcSz,
                        style = Stroke(strokeW, cap = StrokeCap.Round)
                    )
                    // Progress arc
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(Color(0xFF00E5FF), Color(0xFF7B2FBE), Color(0xFFFF2D55), Color(0xFF00E5FF))
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * arcProgress,
                        useCenter = false,
                        topLeft = tl, size = arcSz,
                        style = Stroke(strokeW, cap = StrokeCap.Round)
                    )
                }
                Text("BMI", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

// ─── Modern Suggestion Card ────────────────────────────────────────────────────
@Composable
fun ModernSuggestionCard(suggestion: WeightSuggestion, modifier: Modifier = Modifier) {
    var pressed by remember { mutableStateOf(false) }
    val cardScale by animateFloatAsState(if (pressed) 0.98f else 1f, spring(Spring.DampingRatioMediumBouncy), label = "cs")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .scale(cardScale)
            .shadow(if (pressed) 12.dp else 6.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(0.1f))
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(0.85f))
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(0.7f), Color.Transparent)), RoundedCornerShape(20.dp))
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Icon badge
        Box(
            modifier = Modifier
                .size(56.dp)
                .shadow(6.dp, RoundedCornerShape(16.dp), ambientColor = suggestion.color.copy(0.25f))
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(listOf(suggestion.color.copy(0.12f), suggestion.color.copy(0.06f)))
                )
                .border(1.dp, suggestion.color.copy(0.3f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(suggestion.icon, null, tint = suggestion.color, modifier = Modifier.size(26.dp))
        }

        // Text
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(suggestion.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1C1C1E))
            Text(suggestion.description, fontSize = 13.sp, color = Color(0xFF8E8E93), lineHeight = 18.sp)
        }

        Icon(Icons.Default.ChevronRight, null, tint = suggestion.color, modifier = Modifier.size(18.dp))
    }
}

// ─── Loading Overlay ───────────────────────────────────────────────────────────
@Composable
fun WeightLoadingOverlay() {
    val infiniteTrans = rememberInfiniteTransition(label = "load")
    val rotation by infiniteTrans.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "rot"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(0.3f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(0.95f))
                .padding(32.dp)
        ) {
            Box(modifier = Modifier.size(60.dp), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 5.dp.toPx()
                    val inset = strokeW / 2
                    drawArc(
                        color = Color(0xFFE5E5EA),
                        startAngle = 0f, sweepAngle = 360f, useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - strokeW, size.height - strokeW),
                        style = Stroke(strokeW, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(listOf(Color(0xFFFF3B30), Color(0xFFFF2D55), Color(0xFFFF9500), Color(0xFFFF3B30))),
                        startAngle = rotation - 90f,
                        sweepAngle = 252f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - strokeW, size.height - strokeW),
                        style = Stroke(strokeW, cap = StrokeCap.Round)
                    )
                }
            }
            Text("Calculating BMI...", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1C1C1E))
        }
    }
}

// ─── Helpers ───────────────────────────────────────────────────────────────────
fun categorizeBMI(bmi: Double) = when {
    bmi < 18.5 -> "Underweight"
    bmi < 25   -> "Normal"
    bmi < 30   -> "Overweight"
    else       -> "Obese"
}

fun getSuggestions(category: String): List<WeightSuggestion> = when (category) {
    "Underweight" -> listOf(
        WeightSuggestion("Increase Calorie Intake", "Focus on nutrient-dense foods like nuts, avocados, and healthy oils.", Icons.Default.LocalDining, Color(0xFF34C759)),
        WeightSuggestion("Strength Training", "Build muscle mass with resistance exercises 3–4 times per week.", Icons.Default.FitnessCenter, Color(0xFF007AFF)),
        WeightSuggestion("Frequent Meals", "Eat 5–6 smaller meals throughout the day to increase total calories.", Icons.Default.AccessTime, Color(0xFFFF9500)),
        WeightSuggestion("Consult a Nutritionist", "Professional guidance for healthy weight gain strategies.", Icons.Default.PersonAdd, Color(0xFF7B2FBE))
    )
    "Normal" -> listOf(
        WeightSuggestion("Maintain Balance", "Keep your current lifestyle with balanced nutrition and activity.", Icons.Default.CheckCircle, Color(0xFF34C759)),
        WeightSuggestion("Stay Active", "Continue with 150 minutes of moderate exercise per week.", Icons.Default.DirectionsRun, Color(0xFF007AFF)),
        WeightSuggestion("Monitor Progress", "Regular check-ups help you stay within your healthy range.", Icons.Default.TrendingUp, Color(0xFF32ADE6)),
        WeightSuggestion("Hydrate Well", "Maintain 8–10 glasses of water daily for optimal health.", Icons.Default.Opacity, Color(0xFF5AC8FA))
    )
    "Overweight" -> listOf(
        WeightSuggestion("Calorie Deficit", "Create a moderate calorie deficit through diet and exercise.", Icons.Default.Remove, Color(0xFFFF9500)),
        WeightSuggestion("Cardio Exercise", "30–45 min of cardio activities 4–5 times per week.", Icons.Default.Favorite, Color(0xFFFF3B30)),
        WeightSuggestion("Portion Control", "Use smaller plates and be mindful of portion sizes.", Icons.Default.FitnessCenter, Color(0xFFAC8E68)),
        WeightSuggestion("Whole Foods", "Limit processed and sugary items; focus on whole foods.", Icons.Default.Cancel, Color(0xFFFF2D55))
    )
    else -> listOf(
        WeightSuggestion("Medical Consultation", "See a healthcare professional for a comprehensive plan.", Icons.Default.MedicalServices, Color(0xFFFF3B30)),
        WeightSuggestion("Gradual Changes", "Start with small, sustainable changes to diet and activity.", Icons.Default.EmojiNature, Color(0xFF34C759)),
        WeightSuggestion("Low-Impact Exercise", "Begin with walking or swimming to protect your joints.", Icons.Default.DirectionsRun, Color(0xFF007AFF)),
        WeightSuggestion("Support System", "Join communities or work with professionals for motivation.", Icons.Default.Group, Color(0xFF7B2FBE))
    )
}
