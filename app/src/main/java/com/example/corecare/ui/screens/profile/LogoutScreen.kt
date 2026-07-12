package com.example.corecare.ui.screens.profile

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.corecare.data.UserManager
import com.example.corecare.navigation.Screen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.corecare.data.models.LoginData
import kotlin.random.Random

@Composable
fun LogoutScreen(
    navController: NavController
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userManager = UserManager.getInstance(context)
    val userData by userManager.userDataFlow.collectAsState(initial = null)
    
    var isLoggingOut by remember { mutableStateOf(false) }
    var animateElements by remember { mutableStateOf(false) }
    
    // Continuous animations
    val infiniteTransition = rememberInfiniteTransition(label = "logout_infinite")
    
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    
    val backgroundRotate by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(30000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_rotate"
    )

    LaunchedEffect(Unit) {
        animateElements = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Enhanced Medical Background
        EnhancedMedicalBackground(pulseScale)
        
        // Floating Medical Elements
        FloatingMedicalElements(backgroundRotate)
        
        // Main Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(60.dp))

            // Header Section
            AnimatedVisibility(
                visible = animateElements,
                enter = fadeIn(tween(800, delayMillis = 200)) + slideInVertically(tween(800, delayMillis = 200)) { -30 }
            ) {
                EnhancedHeaderSection(pulseScale)
            }

            Spacer(modifier = Modifier.height(32.dp))

            // User Info Section
            AnimatedVisibility(
                visible = animateElements,
                enter = fadeIn(tween(800, delayMillis = 400)) + slideInVertically(tween(800, delayMillis = 400)) { 20 }
            ) {
                EnhancedUserInfoSection(userData?.emailOrPhone ?: "user@example.com")
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Info Message Section
            AnimatedVisibility(
                visible = animateElements,
                enter = fadeIn(tween(800, delayMillis = 600)) + slideInVertically(tween(800, delayMillis = 600)) { 20 }
            ) {
                EnhancedInfoMessageSection()
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Action Buttons
            AnimatedVisibility(
                visible = animateElements,
                enter = fadeIn(tween(800, delayMillis = 800)) + slideInVertically(tween(800, delayMillis = 800)) { 30 }
            ) {
                EnhancedActionButtons(
                    isLoggingOut = isLoggingOut,
                    onLogout = {
                        isLoggingOut = true
                        scope.launch {
                            delay(1500) // Aesthetic delay
                            userManager.logout()
                            isLoggingOut = false
                            navController.navigate(Screen.Content.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    },
                    onCancel = {
                        navController.popBackStack()
                    }
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Logo Section
            AnimatedVisibility(
                visible = animateElements,
                enter = fadeIn(tween(800, delayMillis = 1000)) + scaleIn(tween(800, delayMillis = 1000), initialScale = 0.9f)
            ) {
                EnhancedLogoSection(pulseScale)
            }

            Spacer(modifier = Modifier.height(40.dp))
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
        
        // Enhanced Loading Overlay
        if (isLoggingOut) {
            EnhancedLoadingOverlay()
        }
    }
}

@Composable
fun EnhancedMedicalBackground(pulseScale: Float) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Base Gradient
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFF5F7FF),
                            Color(0xFFF0F4FF),
                            Color(0xFFEBF0FF)
                        )
                    )
                )
        )
        
        // Medical Pattern overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridSize = 50.dp.toPx()
            val crossSize = 8.dp.toPx()
            
            for (x in 0..(size.width / gridSize).toInt()) {
                for (y in 0..(size.height / gridSize).toInt()) {
                    val opacity = 0.05f
                    val crossColor = Color.Blue.copy(alpha = opacity)
                    
                    val xPos = x * gridSize
                    val yPos = y * gridSize
                    
                    // Horizontal line
                    drawRect(
                        color = crossColor,
                        topLeft = Offset(xPos, yPos - 1.dp.toPx()),
                        size = Size(crossSize, 2.dp.toPx())
                    )
                    // Vertical line
                    drawRect(
                        color = crossColor,
                        topLeft = Offset(xPos + crossSize / 2 - 1.dp.toPx(), yPos - crossSize / 2),
                        size = Size(2.dp.toPx(), crossSize)
                    )
                }
            }
        }
        
        // Animated Pulse Circles
        Box(modifier = Modifier.fillMaxSize()) {
            repeat(3) { index ->
                Box(
                    modifier = Modifier
                        .size((200 + index * 100).dp)
                        .graphicsLayer {
                            val targetScale = pulseScale * (1.0f + index * 0.1f)
                            scaleX = targetScale
                            scaleY = targetScale
                            alpha = 0.3f / (index + 1)
                        }
                        .align(Alignment.Center)
                        .background(Color.Blue.copy(alpha = 0.1f), CircleShape)
                        .padding(2.dp)
                        .clip(CircleShape)
                )
            }
        }
    }
}

@Composable
fun FloatingMedicalElements(rotateAngle: Float) {
    val icons = listOf(
        Icons.Default.Favorite,
        Icons.Default.Add,
        Icons.Default.Healing,
        Icons.Default.MedicalServices,
        Icons.Default.MonitorHeart,
        Icons.Default.HealthAndSafety
    )
    
    Box(modifier = Modifier.fillMaxSize()) {
        repeat(8) { index ->
            val randomX = remember { Random.nextFloat() }
            val randomY = remember { Random.nextFloat() }
            val randomSize = remember { Random.nextInt(15, 30).dp }
            
            Icon(
                imageVector = icons[index % icons.size],
                contentDescription = null,
                tint = Color.Blue.copy(alpha = 0.1f),
                modifier = Modifier
                    .offset(
                        x = (randomX * 400).dp,
                        y = (randomY * 800).dp
                    )
                    .size(randomSize)
                    .rotate(rotateAngle + (index * 45f))
            )
        }
    }
}

@Composable
fun EnhancedHeaderSection(pulseScale: Float) {
    VStack(spacing = 16) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(100.dp)) {
            // Pulse shadow
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .scale(pulseScale)
                    .background(
                        Brush.radialGradient(
                            listOf(Color.Red.copy(alpha = 0.2f), Color.Red.copy(alpha = 0.05f), Color.Transparent)
                        ),
                        CircleShape
                    )
            )
            Icon(
                imageVector = Icons.Default.Logout,
                contentDescription = null,
                tint = Color.Red,
                modifier = Modifier.size(48.dp).scale(pulseScale)
            )
        }
        
        Text(
            text = "Log out from Core Care",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = Color(0xFF1C2130),
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
fun EnhancedUserInfoSection(email: String) {
    VStack(spacing = 16) {
        Text(
            text = "Are you sure you want to\nlog out?",
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            color = Color.Black,
            textAlign = TextAlign.Center,
            lineHeight = 28.sp
        )
        
        Surface(
            color = Color.Blue.copy(alpha = 0.08f),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.Blue.copy(alpha = 0.2f)),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(16.dp), spotColor = Color.Blue.copy(alpha = 0.1f))
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    tint = Color(0xFF3D8CFF),
                    modifier = Modifier.size(28.dp)
                )
                
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Currently logged in as:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Gray
                    )
                    Text(
                        text = email,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.Black
                    )
                }
            }
        }
    }
}

@Composable
fun EnhancedInfoMessageSection() {
    VStack(spacing = 20) {
        Surface(
            color = Color(0xFFE8F5E9), // Light Green
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF4CAF50).copy(alpha = 0.2f)),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(10.dp, RoundedCornerShape(20.dp), spotColor = Color.Green.copy(alpha = 0.1f))
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .background(Color.Green.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🩺", fontSize = 24.sp)
                }
                
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Medical Data Security",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Text(
                        text = "Your medical data will remain secure and encrypted. You'll need to log in again to access your cardiac health information.",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Gray.copy(alpha = 0.8f),
                        lineHeight = 20.sp
                    )
                }
            }
        }
        
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            SecurityFeatureItem(
                icon = Icons.Default.Shield,
                text = "Data Protected",
                color = Color.Blue,
                modifier = Modifier.weight(1f)
            )
            SecurityFeatureItem(
                icon = Icons.Default.Key,
                text = "Encrypted",
                color = Color(0xFFFFA726),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun SecurityFeatureItem(icon: ImageVector, text: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(color.copy(alpha = 0.1f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        }
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Gray,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun EnhancedActionButtons(
    isLoggingOut: Boolean,
    onLogout: () -> Unit,
    onCancel: () -> Unit
) {
    VStack(spacing = 16) {
        Button(
            onClick = onLogout,
            enabled = !isLoggingOut,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .shadow(
                    if (isLoggingOut) 0.dp else 12.dp,
                    RoundedCornerShape(16.dp),
                    spotColor = Color.Red.copy(alpha = 0.4f)
                ),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isLoggingOut) Color.Gray else Color.Red
            ),
            contentPadding = PaddingValues(0.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isLoggingOut) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                Text(
                    text = if (isLoggingOut) "Logging out..." else "Log Out Securely",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        
        Button(
            onClick = onCancel,
            enabled = !isLoggingOut,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .shadow(8.dp, RoundedCornerShape(16.dp), spotColor = Color.Black.copy(alpha = 0.3f)),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Black
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(
                    text = "Cancel & Stay Logged In",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun EnhancedLogoSection(pulseScale: Float) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            color = Color.White.copy(alpha = 0.8f),
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(
                2.dp,
                Brush.linearGradient(listOf(Color.Blue.copy(alpha = 0.3f), Color.Blue.copy(alpha = 0.1f)))
            ),
            modifier = Modifier
                .size(width = 240.dp, height = 80.dp)
                .scale(pulseScale)
                .shadow(15.dp, RoundedCornerShape(20.dp), spotColor = Color.Blue.copy(alpha = 0.1f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                // In a real app, use Image(painterResource(R.drawable.corecarelogo))
                Text(
                    text = "CORE CARE",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF3D8CFF),
                    letterSpacing = 2.sp
                )
            }
        }
        
        Text(
            text = "Stay healthy, stay connected",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color.Gray,
            fontStyle = FontStyle.Italic
        )
    }
}

@Composable
fun EnhancedLoadingOverlay() {
    val infiniteTransition = rememberInfiniteTransition(label = "overlay_infinite")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )
    val scale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color.White.copy(alpha = 0.9f),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .padding(40.dp)
                .shadow(30.dp, RoundedCornerShape(24.dp)),
            border = androidx.compose.foundation.BorderStroke(
                2.dp,
                Brush.linearGradient(listOf(Color.Red.copy(alpha = 0.3f), Color.Blue.copy(alpha = 0.2f)))
            )
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(100.dp)) {
                    // Outer ring
                    Canvas(modifier = Modifier.size(80.dp).scale(scale)) {
                        drawCircle(color = Color.Red.copy(alpha = 0.1f), style = androidx.compose.ui.graphics.drawscope.Stroke(6.dp.toPx()))
                    }
                    // Rotating ring
                    Canvas(modifier = Modifier.size(80.dp).rotate(rotation)) {
                        drawArc(
                            color = Color.Red,
                            startAngle = 0f,
                            sweepAngle = 280f,
                            useCenter = false,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(6.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Logout,
                        contentDescription = null,
                        tint = Color.Red,
                        modifier = Modifier.size(24.dp).alpha(0.8f)
                    )
                }
                
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Logging Out Securely",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Text(
                        text = "Securing your medical data and ending your session safely...",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp
                    )
                }
            }
        }
    }
}

@Composable
fun VStack(
    modifier: Modifier = Modifier,
    spacing: Int = 0,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing.dp),
        horizontalAlignment = horizontalAlignment
    ) {
        content()
    }
}
