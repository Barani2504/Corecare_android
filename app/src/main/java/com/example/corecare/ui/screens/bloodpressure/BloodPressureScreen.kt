package com.example.corecare.ui.screens.bloodpressure

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.corecare.data.UserManager
import com.example.corecare.network.ApiClient
import com.example.corecare.ui.theme.LocalCoreCareColors
import kotlinx.coroutines.launch
import org.json.JSONObject

data class HealthSuggestion(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val color: Color,
    val priority: SuggestionPriority
)

enum class SuggestionPriority {
    LOW, MEDIUM, HIGH
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BloodPressureScreen(
    navController: NavController
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userManager = UserManager.getInstance(context)
    val userId by userManager.userIdFlow.collectAsState(initial = 0)
    val colorScheme = MaterialTheme.colorScheme
    val coreCareColors = LocalCoreCareColors.current

    var systolic by remember { mutableIntStateOf(0) }
    var diastolic by remember { mutableIntStateOf(0) }
    var bpCategory by remember { mutableStateOf("--") }
    var latestBPM by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var isLoadingHR by remember { mutableStateOf(false) }
    var showCitation by remember { mutableStateOf(false) }
    
    // Animations
    var rotationAngle by remember { mutableFloatStateOf(0f) }
    
    LaunchedEffect(Unit) {
        // Fetch latest BP data
        if (userId != null && userId!! > 0) {
            isLoading = true
            isLoadingHR = true
            fetchLatestBPData(userId!!, scope) { sys, dia, cat ->
                systolic = sys
                diastolic = dia
                bpCategory = cat
                isLoading = false
            }
            fetchLatestHR(userId!!, scope) { bpm ->
                latestBPM = bpm
                isLoadingHR = false
            }
        }
    }
    
    // Continuous rotation animation
    LaunchedEffect(Unit) {
        while (true) {
            animate(
                initialValue = rotationAngle,
                targetValue = rotationAngle + 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 20000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                )
            ) { value, _ ->
                rotationAngle = value
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .background(
                Brush.verticalGradient(
                    colors = if (coreCareColors.isDark) {
                        listOf(Color(0xFF0D0F14), Color(0xFF141720))
                    } else {
                        listOf(Color(0xFFF3F6FF), Color(0xFFE6EFFD))
                    }
                )
            )
    ) {
        // Animated background circles
        repeat(6) { index ->
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .offset(
                        x = (100 * ((index % 3) - 1)).dp,
                        y = (200 * ((index / 3))).dp
                    )
                    .rotate(rotationAngle + (index * 60f))
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                colorScheme.primary.copy(alpha = 0.05f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    )
            )
        }
        
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colorScheme.surface.copy(alpha = 0.8f)
                        ) {
                            Box(modifier = Modifier.padding(10.dp)) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = colorScheme.onSurface)
                            }
                        }
                    }
                    
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Blood Pressure",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.primary
                        )
                        Box(
                            modifier = Modifier
                                .width(80.dp)
                                .height(2.dp)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            colorScheme.primary.copy(alpha = 0.6f),
                                            colorScheme.tertiary.copy(alpha = 0.4f)
                                        )
                                    ),
                                    RoundedCornerShape(1.dp)
                                )
                        )
                    }
                    
                    IconButton(onClick = {
                        if (userId != null && userId!! > 0) {
                            isLoading = true
                            isLoadingHR = true
                            fetchLatestBPData(userId!!, scope) { sys, dia, cat ->
                                systolic = sys
                                diastolic = dia
                                bpCategory = cat
                                isLoading = false
                            }
                            fetchLatestHR(userId!!, scope) { bpm ->
                                latestBPM = bpm
                                isLoadingHR = false
                            }
                        }
                    }) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colorScheme.surface.copy(alpha = 0.8f)
                        ) {
                            Box(modifier = Modifier.padding(10.dp)) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
            
            // Main BP Reading Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = coreCareColors.cardBackground.copy(alpha = 0.9f),
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Current Reading",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(getBPColor(bpCategory), CircleShape)
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Systolic
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (systolic > 0) "$systolic" else "--",
                                    fontSize = 52.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFF3B30) // Semantic red
                                )
                                Text(
                                    text = "SYSTOLIC",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurfaceVariant,
                                    letterSpacing = 1.sp
                                )
                            }
                            
                            Spacer(modifier = Modifier.width(32.dp))
                            
                            // Separator
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .background(colorScheme.outline.copy(0.3f), CircleShape)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(24.dp)
                                        .background(colorScheme.outline.copy(0.3f))
                                )
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .background(colorScheme.outline.copy(0.3f), CircleShape)
                                )
                            }
                            
                            Spacer(modifier = Modifier.width(32.dp))
                            
                            // Diastolic
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (diastolic > 0) "$diastolic" else "--",
                                    fontSize = 52.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF9B59B6) // Semantic purple
                                )
                                Text(
                                    text = "DIASTOLIC",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurfaceVariant,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "mmHg",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.primary
                        )
                    }
                }
            }
            
            // Category and Heart Rate Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Category Card
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = coreCareColors.cardBackground.copy(alpha = 0.9f),
                        shadowElevation = 4.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Status",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.onSurfaceVariant
                                )
                                IconButton(
                                    onClick = { showCitation = true },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Info,
                                        contentDescription = "Info",
                                        tint = colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            
                            Text(
                                text = bpCategory,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = getBPColor(bpCategory),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    
                    // Heart Rate Card
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = coreCareColors.cardBackground.copy(alpha = 0.9f),
                        shadowElevation = 4.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Heart Rate",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.onSurfaceVariant
                                )
                                if (isLoadingHR) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = colorScheme.primary
                                    )
                                }
                            }
                            
                            if (latestBPM > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Text(
                                        text = "$latestBPM",
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onBackground
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "bpm",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = getHRColor(latestBPM).copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Text(
                                        text = getHRCategory(latestBPM),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = getHRColor(latestBPM),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = "--",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
            
            // Health Insights Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daily Insights",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onBackground
                        )
                        Surface(
                            color = colorScheme.primary.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text(
                                text = "Personalized",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                    
                    val suggestions = getDynamicSuggestions(systolic, diastolic, bpCategory, latestBPM)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        suggestions.chunked(2).forEach { rowItems ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                rowItems.forEach { suggestion ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        HealthInsightCard(suggestion)
                                    }
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
            
            item { Spacer(modifier = Modifier.height(100.dp)) }
        }
        
        // Loading Overlay
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colorScheme.surface,
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = colorScheme.primary)
                        Spacer(modifier = Modifier.height(20.dp))
                        Text("Updating data...", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
    
    // Medical Citation Dialog
    if (showCitation) {
        AlertDialog(
            onDismissRequest = { showCitation = false },
            containerColor = colorScheme.surface,
            title = { 
                Text(
                    "Blood Pressure Standards", 
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onBackground
                ) 
            },
            text = {
                Column {
                    Text(
                        text = "American Heart Association (AHA) and American College of Cardiology (ACC) standards for cardiovascular health.",
                        fontSize = 14.sp,
                        color = colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Source: heart.org/bloodpressure",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.primary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showCitation = false }) {
                    Text("Got it", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun HealthInsightCard(suggestion: HealthSuggestion) {
    val coreCareColors = LocalCoreCareColors.current
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = coreCareColors.cardBackground.copy(alpha = 0.9f),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(suggestion.color.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = suggestion.icon,
                        contentDescription = null,
                        tint = suggestion.color,
                        modifier = Modifier.size(18.dp)
                    )
                }
                
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            when (suggestion.priority) {
                                SuggestionPriority.HIGH -> Color(0xFFFF3B30)
                                SuggestionPriority.MEDIUM -> Color(0xFFFF9500)
                                SuggestionPriority.LOW -> Color(0xFF34C759)
                            },
                            CircleShape
                        )
                )
            }
            
            Text(
                text = suggestion.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onBackground,
                maxLines = 1
            )
            
            Text(
                text = suggestion.description,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = colorScheme.onSurfaceVariant,
                lineHeight = 16.sp,
                maxLines = 4
            )
        }
    }
}

// Helper Functions
private fun getBPColor(category: String): Color {
    return when {
        category.contains("Normal", ignoreCase = true) -> Color(0xFF34C759)
        category.contains("Elevated", ignoreCase = true) -> Color(0xFFFF9500)
        category.contains("High", ignoreCase = true) || category.contains("Hypertension", ignoreCase = true) -> Color(0xFFFF3B30)
        else -> Color.Gray
    }
}

private fun getHRCategory(bpm: Int): String {
    return when {
        bpm < 60 -> "Low"
        bpm <= 100 -> "Normal"
        else -> "High"
    }
}

private fun getHRColor(bpm: Int): Color {
    return when {
        bpm < 60 -> Color(0xFF007AFF) // Blue
        bpm <= 100 -> Color(0xFF34C759) // Green
        else -> Color(0xFFFF3B30) // Red
    }
}

private fun getDynamicSuggestions(
    systolic: Int,
    diastolic: Int,
    category: String,
    bpm: Int
): List<HealthSuggestion> {
    val suggestions = mutableListOf<HealthSuggestion>()
    
    // BP Status
    val bpAdvice = when {
        systolic < 120 && diastolic < 80 -> "Your levels are optimal. Continue your healthy routine."
        systolic < 130 && diastolic < 80 -> "Slightly elevated. Monitor salt and activity levels."
        systolic < 140 || diastolic < 90 -> "Hypertension Stage 1. Manage stress and diet."
        else -> "Consult a healthcare provider for professional evaluation."
    }
    
    suggestions.add(
        HealthSuggestion(
            id = "bp_status",
            title = "Overall Status",
            description = bpAdvice,
            icon = Icons.Default.Favorite,
            color = getBPColor(category),
            priority = if (systolic >= 140 || diastolic >= 90) SuggestionPriority.HIGH else SuggestionPriority.MEDIUM
        )
    )
    
    // Diet
    suggestions.add(
        HealthSuggestion(
            id = "diet",
            title = "Potassium Rich",
            description = "Foods like bananas and leafy greens help balance sodium levels.",
            icon = Icons.Default.Info,
            color = Color(0xFF34C759),
            priority = SuggestionPriority.MEDIUM
        )
    )
    
    // Exercise
    suggestions.add(
        HealthSuggestion(
            id = "exercise",
            title = "Aero Activity",
            description = "30 mins of brisk walking daily improves heart efficiency.",
            icon = Icons.Default.DirectionsWalk,
            color = Color(0xFF007AFF),
            priority = SuggestionPriority.MEDIUM
        )
    )
    
    // Stress
    if (bpm > 90 || category.contains("High")) {
        suggestions.add(
            HealthSuggestion(
                id = "stress",
                title = "Calm Breath",
                description = "4-7-8 breathing technique effectively lowers resting HR.",
                icon = Icons.Default.Air,
                color = Color(0xFF9B59B6),
                priority = SuggestionPriority.HIGH
            )
        )
    } else {
        suggestions.add(
            HealthSuggestion(
                id = "sleep",
                title = "Restorative Sleep",
                description = "Quality sleep stabilizes nocturnal BP dipping patterns.",
                icon = Icons.Default.NightsStay,
                color = Color(0xFF5CA3FF),
                priority = SuggestionPriority.LOW
            )
        )
    }
    
    return suggestions
}

private fun fetchLatestBPData(
    userId: Int,
    scope: kotlinx.coroutines.CoroutineScope,
    onResult: (Int, Int, String) -> Unit
) {
    scope.launch {
        try {
            val response = ApiClient.apiService.getLatestBloodPressure(userId)
            if (response.status == "success" && response.data != null) {
                val sys = response.data.systolic ?: 0
                val dia = response.data.diastolic ?: 0
                val cat = response.data.category ?: "--"
                onResult(sys, dia, cat)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

private fun fetchLatestHR(
    userId: Int,
    scope: kotlinx.coroutines.CoroutineScope,
    onResult: (Int) -> Unit
) {
    scope.launch {
        try {
            val response = ApiClient.apiService.getLatestHeartRate(userId)
            if (response.status == "success") {
                onResult(response.bpm ?: 0)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
