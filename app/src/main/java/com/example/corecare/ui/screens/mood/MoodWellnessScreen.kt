package com.example.corecare.ui.screens.mood

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.corecare.data.UserManager
import com.example.corecare.network.ApiClient
import com.example.corecare.data.models.MoodWellnessPayload
import com.example.corecare.ui.theme.LocalCoreCareColors
import android.util.Log
import kotlinx.coroutines.launch

// Mood types
enum class MoodType(val displayName: String, val emoji: String, val color: Color) {
    VERY_HAPPY("Very Happy", "😄", Color(0xFFFFD700)),
    HAPPY("Happy", "😊", Color(0xFF4CAF50)),
    NEUTRAL("Neutral", "😐", Color(0xFF34C759)),
    SAD("Sad", "😔", Color(0xFF8E8E93)),
    VERY_SAD("Very Sad", "😢", Color(0xFFAF52DE)),
    ANXIOUS("Anxious", "😰", Color(0xFFFF9500)),
    STRESSED("Stressed", "😤", Color(0xFFFF3B30))
}

// Symptom types
enum class SymptomType(
    val displayName: String, 
    val icon: ImageVector, 
    val color: Color,
    val description: String
) {
    FATIGUE("Fatigue", Icons.Default.Hotel, Color(0xFF5856D6), "Feeling tired"),
    SHORTNESS_OF_BREATH("Breathing", Icons.Default.Air, Color(0xFFFF3B30), "Difficulty breathing"),
    PALPITATIONS("Palpitations", Icons.Default.Favorite, Color(0xFFFF2D55), "Irregular heartbeat"),
    HEADACHE("Headache", Icons.Default.Healing, Color(0xFFAF52DE), "Head pressure"),
    DIZZINESS("Dizziness", Icons.Default.RotateRight, Color(0xFF5AC8FA), "Lightheadedness"),
    CHEST_PAIN("Chest Pain", Icons.Default.Warning, Color(0xFFFF3B30), "Chest discomfort"),
    JOINT_PAIN("Joint Pain", Icons.Default.DirectionsWalk, Color(0xFFAC8E68), "Aching joints"),
    MUSCLE_ACHES("Muscle Aches", Icons.Default.FitnessCenter, Color(0xFFFF9500), "Soreness"),
    SLEEP_ISSUES("Sleep Issues", Icons.Default.NightsStay, Color(0xFF007AFF), "Difficulty sleeping")
}

data class HealthInsight(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val color: Color,
    val urgency: InsightUrgency
)

enum class InsightUrgency {
    POSITIVE, NEUTRAL, MODERATE, CRITICAL
}

@Composable
fun MoodWellnessScreen(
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
    var selectedMood by remember { mutableStateOf(MoodType.NEUTRAL) }
    var selectedSymptoms by remember { mutableStateOf(setOf<SymptomType>()) }
    var contextNote by remember { mutableStateOf("") }
    var currentBPM by remember { mutableIntStateOf(72) }
    var isLoading by remember { mutableStateOf(false) }
    var showSuccessAnimation by remember { mutableStateOf(false) }
    
    // Fetch latest BPM
    LaunchedEffect(currentUserId) {
        if (currentUserId != null && currentUserId!! > 0) {
            try {
                val response = ApiClient.apiService.getLatestHeartRate(currentUserId!!)
                if (response.status == "success") {
                    currentBPM = response.bpm ?: 72
                }
            } catch (e: Exception) {
                Log.e("MoodWellness", "Error fetching BPM", e)
            }
        }
    }
    
    // Animation states
    var headerAnimated by remember { mutableStateOf(false) }
    var moodAnimated by remember { mutableStateOf(false) }
    var symptomsAnimated by remember { mutableStateOf(false) }
    var insightsAnimated by remember { mutableStateOf(false) }
    
    val dynamicInsights = remember(selectedMood, selectedSymptoms) {
        buildList {
            when (selectedMood) {
                MoodType.VERY_HAPPY -> add(HealthInsight(Icons.Default.WbSunny, "Peak Vitality", "High morale enhances recovery.", Color(0xFFFFD700), InsightUrgency.POSITIVE))
                MoodType.VERY_SAD, MoodType.STRESSED -> add(HealthInsight(Icons.Default.Hearing, "Quiet Moment", "Guided breathing recommended.", Color(0xFFFF3B30), InsightUrgency.CRITICAL))
                MoodType.ANXIOUS -> add(HealthInsight(Icons.Default.Bolt, "Nervous Energy", "Hydration and walking helps.", Color(0xFFFF9500), InsightUrgency.MODERATE))
                else -> {}
            }
            if (selectedSymptoms.contains(SymptomType.CHEST_PAIN) || selectedSymptoms.contains(SymptomType.SHORTNESS_OF_BREATH)) {
                add(HealthInsight(Icons.Default.Warning, "Urgent Notice", "Contact physician if pain persists.", Color(0xFFFF3B30), InsightUrgency.CRITICAL))
            }
        }
    }
    
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(100)
        headerAnimated = true
        kotlinx.coroutines.delay(150)
        moodAnimated = true
        kotlinx.coroutines.delay(150)
        symptomsAnimated = true
        kotlinx.coroutines.delay(150)
        insightsAnimated = true
    }
    
    fun saveEntry() {
        val userId = currentUserId ?: 0
        if (userId <= 0) return
        
        scope.launch {
            isLoading = true
            try {
                val symptomsList = selectedSymptoms.map { it.displayName }
                val response = ApiClient.apiService.storeMoodWellness(
                    MoodWellnessPayload(
                        userId = userId,
                        mood = selectedMood.displayName,
                        symptoms = symptomsList,
                        heartRate = currentBPM,
                        contextNote = contextNote
                    )
                )
                
                if (response.status == "success") {
                    showSuccessAnimation = true
                    kotlinx.coroutines.delay(1500)
                    showSuccessAnimation = false
                    onNavigateToHome()
                }
            } catch (e: Exception) {
                Log.e("MoodWellness", "API Error", e)
            } finally {
                isLoading = false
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
                        listOf(Color(0xFF0D0F14), Color(0xFF141A26))
                    } else {
                        listOf(Color(0xFFF9FAFF), Color(0xFFF0F4FF))
                    }
                )
            )
    ) {
        FloatingParticlesBackground()
        
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            item {
                MoodWellnessHeader(
                    currentBPM = currentBPM,
                    onNavigateBack = onNavigateBack,
                    animated = headerAnimated
                )
            }
            
            item {
                MoodSelectionSection(
                    selectedMood = selectedMood,
                    onMoodSelected = { selectedMood = it },
                    animated = moodAnimated
                )
            }
            
            item {
                SymptomsSection(
                    selectedSymptoms = selectedSymptoms,
                    onSymptomToggled = { symptom ->
                        selectedSymptoms = if (symptom in selectedSymptoms) selectedSymptoms - symptom else selectedSymptoms + symptom
                    },
                    animated = symptomsAnimated
                )
            }
            
            item {
                ContextNoteSection(
                    note = contextNote,
                    onNoteChanged = { contextNote = it },
                    animated = insightsAnimated
                )
            }
            
            if (dynamicInsights.isNotEmpty()) {
                item {
                    InsightsSection(
                        insights = dynamicInsights,
                        animated = insightsAnimated
                    )
                }
            }
            
            item {
                SaveButton(
                    onSave = { saveEntry() },
                    isLoading = isLoading,
                    animated = insightsAnimated
                )
            }
        }
        
        if (showSuccessAnimation) {
            SuccessOverlay()
        }
    }
}

@Composable
fun FloatingParticlesBackground() {
    val coreCareColors = LocalCoreCareColors.current
    val particleColor = if (coreCareColors.isDark) Color(0xFF2196F3).copy(alpha = 0.05f) else Color(0xFF2196F3).copy(alpha = 0.08f)
    
    Box(modifier = Modifier.fillMaxSize()) {
        repeat(8) { index ->
            val infiniteTransition = rememberInfiniteTransition(label = "particle_$index")
            val offsetY by infiniteTransition.animateFloat(
                initialValue = 1000f,
                targetValue = -200f,
                animationSpec = infiniteRepeatable(
                    animation = tween((10000..20000).random(), easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "offset_$index"
            )
            
            Box(
                modifier = Modifier
                    .offset(x = (index * 50).dp, y = offsetY.dp)
                    .size((20..40).random().dp)
                    .clip(CircleShape)
                    .background(particleColor)
            )
        }
    }
}

@Composable
fun MoodWellnessHeader(
    currentBPM: Int,
    onNavigateBack: () -> Unit,
    animated: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    val coreCareColors = LocalCoreCareColors.current

    AnimatedVisibility(
        visible = animated,
        enter = fadeIn() + slideInVertically(initialOffsetY = { -50 })
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(coreCareColors.cardBackground)
                ) {
                    Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = colorScheme.primary)
                }
                
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Wellness Log",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black,
                        color = colorScheme.onBackground
                    )
                    Text(
                        text = "Sync your mental vitality",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = coreCareColors.cardBackground)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF2D55).copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFFF2D55),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    
                    Spacer(modifier = Modifier.width(20.dp))
                    
                    Column {
                        Text(
                            text = "Reference Heart Rate",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "$currentBPM",
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Black,
                                color = colorScheme.onBackground
                            )
                            Text(
                                text = " BPM",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MoodSelectionSection(
    selectedMood: MoodType,
    onMoodSelected: (MoodType) -> Unit,
    animated: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    val coreCareColors = LocalCoreCareColors.current

    AnimatedVisibility(
        visible = animated,
        enter = fadeIn() + slideInVertically(initialOffsetY = { 50 })
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Current State",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 20.dp)
            )
            
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp)
            ) {
                items(MoodType.entries) { mood ->
                    val isSelected = mood == selectedMood
                    
                    Column(
                        modifier = Modifier
                            .clickable { onMoodSelected(mood) }
                            .width(85.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(75.dp)
                                .shadow(
                                    elevation = if (isSelected) 12.dp else 2.dp,
                                    shape = RoundedCornerShape(22.dp),
                                    spotColor = mood.color
                                ),
                            shape = RoundedCornerShape(22.dp),
                            color = if (isSelected) mood.color.copy(alpha = 0.2f) else coreCareColors.cardBackground,
                            border = BorderStroke(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) mood.color else colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = mood.emoji,
                                    fontSize = 36.sp,
                                    modifier = Modifier.scale(if (isSelected) 1.2f else 1f)
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Text(
                            text = mood.displayName,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (isSelected) mood.color else colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SymptomsSection(
    selectedSymptoms: Set<SymptomType>,
    onSymptomToggled: (SymptomType) -> Unit,
    animated: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    val coreCareColors = LocalCoreCareColors.current

    AnimatedVisibility(
        visible = animated,
        enter = fadeIn() + slideInVertically(initialOffsetY = { 50 })
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Health Markers",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SymptomType.entries.chunked(3).forEach { rowSymptoms ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowSymptoms.forEach { symptom ->
                            val isSelected = symptom in selectedSymptoms
                            
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSymptomToggled(symptom) },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) symptom.color.copy(alpha = 0.12f) else coreCareColors.cardBackground
                                ),
                                border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, symptom.color) else null
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = symptom.icon,
                                        contentDescription = null,
                                        tint = if (isSelected) symptom.color else colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = symptom.displayName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) symptom.color else colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        repeat(3 - rowSymptoms.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
fun ContextNoteSection(
    note: String,
    onNoteChanged: (String) -> Unit,
    animated: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    val coreCareColors = LocalCoreCareColors.current

    AnimatedVisibility(
        visible = animated,
        enter = fadeIn() + slideInVertically(initialOffsetY = { 50 })
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Journal Entry",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            
            OutlinedTextField(
                value = note,
                onValueChange = onNoteChanged,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("How was your day?") },
                shape = RoundedCornerShape(20.dp),
                minLines = 3,
                maxLines = 5,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colorScheme.primary,
                    unfocusedContainerColor = coreCareColors.cardBackground,
                    focusedContainerColor = coreCareColors.cardBackground
                )
            )
        }
    }
}

@Composable
fun InsightsSection(
    insights: List<HealthInsight>,
    animated: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    val coreCareColors = LocalCoreCareColors.current

    AnimatedVisibility(
        visible = animated,
        enter = fadeIn() + slideInVertically(initialOffsetY = { 50 })
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Dynamic Analysis",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            
            insights.forEach { insight ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = coreCareColors.cardBackground),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(insight.color.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = insight.icon, contentDescription = null, tint = insight.color, modifier = Modifier.size(26.dp))
                        }
                        
                        Spacer(modifier = Modifier.width(16.dp))
                        
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = insight.title, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = insight.color)
                            Text(text = insight.description, fontSize = 13.sp, color = colorScheme.onSurfaceVariant)
                        }
                        
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = insight.color.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = insight.urgency.name,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = insight.color,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SaveButton(
    onSave: () -> Unit,
    isLoading: Boolean,
    animated: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme

    AnimatedVisibility(
        visible = animated,
        enter = fadeIn() + slideInVertically(initialOffsetY = { 50 })
    ) {
        Button(
            onClick = onSave,
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .height(64.dp)
                .shadow(16.dp, RoundedCornerShape(20.dp), spotColor = colorScheme.primary),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colorScheme.primary),
            enabled = !isLoading
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
            } else {
                Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = "Finalize Log", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
fun SuccessOverlay() {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.size(220.dp),
            shape = CircleShape,
            colors = CardDefaults.cardColors(containerColor = colorScheme.surface)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color(0xFF34C759),
                        modifier = Modifier.size(80.dp)
                    )
                    Text("Saved!", fontWeight = FontWeight.Bold, color = Color(0xFF34C759))
                }
            }
        }
    }
}
