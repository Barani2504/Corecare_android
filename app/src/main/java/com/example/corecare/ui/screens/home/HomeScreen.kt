package com.example.corecare.ui.screens.home

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.example.corecare.data.UserManager
import com.example.corecare.navigation.Screen
import com.example.corecare.network.ApiClient
import com.example.corecare.util.AvatarHelper
import com.example.corecare.ui.theme.LocalCoreCareColors
import android.util.Log
import kotlinx.coroutines.launch

/**
 * Home Screen - Main dashboard after login
 * Equivalent to HomePageView.swift from iOS app
 */
@Composable
fun HomeScreen(
    navController: NavHostController
) {
    val context = LocalContext.current
    val userManager = UserManager.getInstance(context)
    val scope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme
    val coreCareColors = LocalCoreCareColors.current
    
    var userName by remember { mutableStateOf("User") }
    var userId by remember { mutableIntStateOf(0) }
    var userAvatar by remember { mutableStateOf("") }
    
    // Health data states
    var latestBpm by remember { mutableIntStateOf(0) }
    var latestSystolic by remember { mutableIntStateOf(0) }
    var latestDiastolic by remember { mutableIntStateOf(0) }
    var latestWeight by remember { mutableStateOf<Double?>(null) }
    var latestBmi by remember { mutableStateOf<Double?>(null) }
    var latestMood by remember { mutableStateOf("") }
    var isLoadingData by remember { mutableStateOf(false) }
    
    // Load user data and health metrics
    LaunchedEffect(Unit) {
        val userData = userManager.getCurrentUserData()
        userId = userData?.userId ?: 0
        userName = userData?.name ?: "User"
        
        // Fetch user avatar from profile
        if (userId > 0) {
            try {
                Log.d("HomeScreen", "Fetching user profile for avatar")
                val profileResponse = ApiClient.apiService.getUserDetails(userId)
                if (profileResponse.status == "success" && profileResponse.data != null) {
                    userAvatar = profileResponse.data.avatar ?: ""
                    userName = profileResponse.data.name // Fetch the latest name from profile
                    Log.i("HomeScreen", "User profile synced: $userName, Avatar: $userAvatar")
                }
            } catch (e: Exception) {
                Log.e("HomeScreen", "Error fetching user avatar", e)
            }
        }
        
        if (userId > 0) {
            isLoadingData = true
            Log.d("HomeScreen", "Loading dashboard data for userId: $userId")
            
            // Fetch latest heart rate
            scope.launch {
                try {
                    val hrResponse = ApiClient.apiService.getLatestHeartRate(userId)
                    if (hrResponse.status == "success" && hrResponse.bpm != null) {
                        latestBpm = hrResponse.bpm ?: 0
                    }
                } catch (e: Exception) {
                    Log.e("HomeScreen", "Error fetching heart rate", e)
                }
            }
            
            // Fetch latest blood pressure
            scope.launch {
                try {
                    val bpResponse = ApiClient.apiService.getLatestBloodPressure(userId)
                    if (bpResponse.status == "success" && bpResponse.data != null) {
                        latestSystolic = bpResponse.data.systolic
                        latestDiastolic = bpResponse.data.diastolic
                    }
                } catch (e: Exception) {
                    Log.e("HomeScreen", "Error fetching blood pressure", e)
                }
            }
            
            // Fetch latest weight
            scope.launch {
                try {
                    val weightResponse = ApiClient.apiService.getLatestWeight(userId)
                    if (weightResponse.status == "success" && weightResponse.data != null) {
                        latestWeight = weightResponse.data.weight
                        latestBmi = weightResponse.data.bmi
                    }
                } catch (e: Exception) {
                    Log.e("HomeScreen", "Error fetching weight", e)
                }
            }
            
            // Fetch latest mood
            scope.launch {
                try {
                    val moodResponse = ApiClient.apiService.getLatestMood(userId)
                    if (moodResponse.status == "success" ) {
                        latestMood = moodResponse.mood ?: ""
                    }
                } catch (e: Exception) {
                    Log.e("HomeScreen", "Error fetching mood", e)
                } finally {
                    isLoadingData = false
                }
            }
        } else {
            Log.w("HomeScreen", "Invalid userId: $userId")
        }
    }
    
    // Theme-aware gradients
    val backgroundBrush = Brush.verticalGradient(
        colors = if (coreCareColors.isDark) {
            listOf(Color(0xFF0D0F14), Color(0xFF111520))
        } else {
            listOf(Color(0xFFF8F9FF), Color(0xFFF5F7FF))
        }
    )
    
    val heroGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF3D8CFF),
            Color(0xFF526EFA),
            Color(0xFF7352F3)
        )
    )
    
    val aiGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF26D9A6),
            Color(0xFF14BFA0)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .background(backgroundBrush)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header
            HeaderView(
                userName = userName,
                userAvatar = userAvatar
            ) {
                if (userId > 0) {
                    navController.navigate(Screen.UserDetails.createRoute(userId))
                }
            }
            
            LazyColumn(
                contentPadding = PaddingValues(bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                // Hero Section
                item {
                    WelcomeHeroSection(heroGradient)
                }
                
                // Quick Check
                item {
                    QuickCheckSection(
                        onViewAllClick = {
                            navController.navigate(Screen.History.route)
                        },
                        onMeasureHeartRateClick = {
                            navController.navigate(Screen.HeartRateCheck.route)
                        }
                    )
                }
                
                // Health Metrics Grid
                item {
                    HealthMetricsGrid(
                        onNavigateToHeartRate = { navController.navigate(Screen.HeartRateCheck.route) },
                        onNavigateToWeight = { navController.navigate(Screen.Weight.route) },
                        onNavigateToBP = { navController.navigate(Screen.BloodPressure.route) },
                        onNavigateToMood = { navController.navigate(Screen.MoodWellness.route) },
                        latestBpm = latestBpm,
                        latestSystolic = latestSystolic,
                        latestDiastolic = latestDiastolic,
                        latestWeight = latestWeight,
                        latestBmi = latestBmi,
                        latestMood = latestMood,
                        isLoading = isLoadingData
                    )
                }
                
                // AI Assistant Section
                item {
                    AIAssistantSection(aiGradient) {
                        navController.navigate(Screen.AIAssistant.route)
                    }
                }
            }
        }
    }
}

@Composable
fun HeaderView(
    userName: String,
    userAvatar: String = "",
    onProfileClick: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val coreCareColors = LocalCoreCareColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Welcome back,",
                fontSize = 16.sp,
                color = colorScheme.onSurfaceVariant
            )
            Text(
                text = userName,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onBackground
            )
        }
        
        Box(
            modifier = Modifier
                .size(50.dp)
                .shadow(8.dp, CircleShape, spotColor = Color(0xFF3D8CFF).copy(alpha = 0.2f))
                .clip(CircleShape)
                .background(coreCareColors.cardBackground)
                .clickable(onClick = onProfileClick),
            contentAlignment = Alignment.Center
        ) {
            val drawableId = AvatarHelper.getAvatarDrawable(context, userAvatar)
            if (drawableId != 0) {
                Image(
                    painter = painterResource(id = drawableId),
                    contentDescription = "Profile",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Profile",
                    tint = Color(0xFF3D8CFF),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun WelcomeHeroSection(gradient: Brush) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(15.dp, RoundedCornerShape(20.dp), spotColor = Color(0xFF3D8CFF).copy(alpha = 0.3f))
            .background(gradient, RoundedCornerShape(20.dp))
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Your Health",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Dashboard",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.9f)
                )
                Text(
                    text = "Track, monitor, and improve your wellbeing",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(60.dp)
            )
        }
    }
}

@Composable
fun QuickCheckSection(
    onViewAllClick: () -> Unit,
    onMeasureHeartRateClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val coreCareColors = LocalCoreCareColors.current

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Quick Check",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onBackground
            )
            Text(
                text = "View All",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF3D8CFF),
                modifier = Modifier.clickable { onViewAllClick() }
            )
        }
        
        CardButton(
            title = "Measure Heart Rate",
            subtitle = "Get instant heart rate reading",
            icon = Icons.Default.Favorite,
            iconColor = Color.Red,
            backgroundColor = coreCareColors.cardBackground,
            onClick = onMeasureHeartRateClick
        )
    }
}

@Composable
fun HealthMetricsGrid(
    onNavigateToHeartRate: () -> Unit,
    onNavigateToWeight: () -> Unit,
    onNavigateToBP: () -> Unit,
    onNavigateToMood: () -> Unit,
    latestBpm: Int,
    latestSystolic: Int,
    latestDiastolic: Int,
    latestWeight: Double?,
    latestBmi: Double?,
    latestMood: String,
    isLoading: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "Health Metrics",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = colorScheme.onBackground
        )
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            // Left Column
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                MetricCard(
                    title = "Heart Rate",
                    value = if (latestBpm > 0) "$latestBpm" else "--",
                    subtitle = if (isLoading && latestBpm == 0) "Reading..." else "Latest Reading",
                    icon = Icons.Default.Favorite,
                    color = Color.Red,
                    onClick = onNavigateToHeartRate
                )
                MetricCard(
                    title = "Blood Pressure",
                    value = if (latestSystolic > 0) "$latestSystolic/$latestDiastolic" else "--/--",
                    subtitle = if (isLoading && latestSystolic == 0) "Reading..." else "Latest BP",
                    icon = Icons.Default.FavoriteBorder,
                    color = Color(0xFF9C27B0),
                    onClick = onNavigateToBP
                )
            }
            // Right Column
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                MetricCard(
                    title = "BMI Index",
                    value = if (latestBmi != null) String.format("%.1f", latestBmi) else "--",
                    subtitle = if (isLoading && latestBmi == null) "Reading..." else "Body Mass Index",
                    icon = Icons.Default.Info,
                    color = Color(0xFFFF9800),
                    onClick = onNavigateToWeight
                )
                MetricCard(
                    title = "Mood & Wellness",
                    value = if (latestMood.isNotEmpty()) latestMood else "Unknown",
                    subtitle = if (isLoading && latestMood.isEmpty()) "Loading..." else "Daily Status",
                    icon = Icons.Default.Face,
                    color = Color(0xFF2196F3),
                    onClick = onNavigateToMood
                )
            }
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    val coreCareColors = LocalCoreCareColors.current
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        color = coreCareColors.cardBackground,
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(color.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                }
                Icon(
                    imageVector = Icons.Default.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            
            Column {
                Text(
                    text = value,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onBackground
                )
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    color = color.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = color,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AIAssistantSection(gradient: Brush, onClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "AI Assistant",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = colorScheme.onBackground
        )
        
        CardButton(
            title = "Core Care Assistant",
            subtitle = "Get personalized health insights",
            icon = Icons.Default.Star,
            iconColor = Color.White,
            backgroundColor = Color.Transparent,
            backgroundBrush = gradient,
            textColor = Color.White,
            onClick = onClick
        )
    }
}

@Composable
fun CardButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    backgroundColor: Color,
    backgroundBrush: Brush? = null,
    textColor: Color = MaterialTheme.colorScheme.onBackground,
    onClick: () -> Unit
) {
    Surface(
        color = if (backgroundBrush == null) backgroundColor else Color.Transparent,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = if (backgroundBrush == null) 6.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (backgroundBrush != null) 8.dp else 0.dp, RoundedCornerShape(16.dp), spotColor = Color.Green.copy(alpha = 0.3f))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.then(
                if (backgroundBrush != null) Modifier.background(backgroundBrush) else Modifier
            )
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .background(
                            if (backgroundBrush != null) Color.White.copy(alpha = 0.2f) else iconColor.copy(alpha = 0.15f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Text(
                        text = subtitle,
                        fontSize = 14.sp,
                        color = textColor.copy(alpha = if (backgroundBrush != null) 0.9f else 0.6f)
                    )
                }
                
                Spacer(modifier = Modifier.weight(1f))
                
                Icon(
                    imageVector = Icons.Default.KeyboardArrowRight,
                    contentDescription = null,
                    tint = textColor.copy(alpha = 0.8f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
