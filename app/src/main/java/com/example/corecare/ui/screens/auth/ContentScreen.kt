package com.example.corecare.ui.screens.auth

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Content Screen - Welcome/Landing page before login
 * Equivalent to ContentView.swift from iOS app
 * Features:
 * - Animated background gradient
 * - Floating particles effect
 * - Bouncy buttons with shimmer
 * - Responsive layout
 */
@Composable
fun ContentScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToRegister: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val screenWidth = configuration.screenWidthDp.dp

    // Animation states
    var logoScale by remember { mutableStateOf(0.8f) }
    var buttonsOffset by remember { mutableStateOf(50.dp) }

    LaunchedEffect(Unit) {
        animate(
            initialValue = 0.8f,
            targetValue = 1.0f,
            animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow)
        ) { value, _ -> logoScale = value }
    }

    LaunchedEffect(Unit) {
        animate(
            initialValue = 50f,
            targetValue = 0f,
            animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow)
        ) { value, _ -> buttonsOffset = value.dp }
    }
    
    // Background Gradient
    val backgroundBrush = Brush.linearGradient(
        colors = listOf(
            Color.White,
            Color(0xFFE3F2FD), // Light Blue
            Color(0xFFE0F7FA)  // Light Cyan
        ),
        start = Offset(0f, 0f),
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        // Floating Particles
        FloatingParticles()

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(screenHeight * 0.08f))

            // Logo Section
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .scale(logoScale)
                    .padding(bottom = screenHeight * 0.02f)
            ) {
                // Glow effect (simulated with a blurred box behind)
//                Box(
//                    modifier = Modifier
//                        .size(screenWidth * 0.6f)
//                        .blur(30.dp)
//                        .background(Color.Blue.copy(alpha = 0.3f), CircleShape)
//                )
                
                // Placeholder for Logo - Using Icon for now
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Core Care Logo",
                    tint = Color(0xFF2196F3), // Core Blue
                    modifier = Modifier
                        .size(screenWidth * 0.5f)
                        .shadow(elevation = 15.dp, shape = CircleShape, spotColor = Color.Blue.copy(alpha = 0.3f))
                )
            }

            // App Title
            Text(
                text = "CoreCare",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.Black,
                    // font = FontFamily(Font(R.font.iceland_regular)) // TODO: Add font
                ),
                color = Color(0xFF1565C0), // Darker Blue
                modifier = Modifier
                    .scale(logoScale * 0.9f)
                    .padding(horizontal = 24.dp)
            )
            
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Self Monitoring and Cardiac Care App",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color(0xFF1976D2),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .scale(logoScale * 0.9f)
                    .padding(horizontal = 32.dp)
            )

            Spacer(modifier = Modifier.weight(1f))

            // Buttons Section
            Column(
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset(y = buttonsOffset)
                    .padding(bottom = maxOf(30.dp, screenHeight * 0.1f))
            ) {
                // Login Button
                BouncyButton(
                    text = "Login",
                    icon = Icons.Default.Person,
                    backgroundColor = Color(0xFF4CAF50), // Green
                    onClick = onNavigateToLogin,
                    modifier = Modifier.width(minOf(screenWidth * 0.75f, 320.dp))
                )

                // Register Button
                BouncyButton(
                    text = "Register",
                    icon = Icons.Default.Person, // Should be person_add
                    backgroundColor = Color(0xFF2196F3), // Blue
                    onClick = onNavigateToRegister,
                    modifier = Modifier.width(minOf(screenWidth * 0.75f, 320.dp))
                )
                
                // Decorative Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 20.dp)
                ) {
                    repeat(5) { index ->
                        val scale by rememberInfiniteTransition(label = "dots").animateFloat(
                            initialValue = 1f,
                            targetValue = if (index == 2) 1.4f else 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1000, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse
                            ), label = "dots_scale"
                        )
                        
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .scale(scale)
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = listOf(Color.Blue.copy(alpha = 0.6f), Color.Cyan.copy(alpha = 0.4f))
                                    ),
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingParticles() {
    val particles = remember { List(6) { RandomParticle() } }
    
    Box(modifier = Modifier.fillMaxSize()) {
        particles.forEach { particle ->
            val infiniteTransition = rememberInfiniteTransition(label = "particle")
            val yOffset by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 100f, // Simplified movement
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = particle.duration, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ), label = "particle_move"
            )
            
            Box(
                modifier = Modifier
                    .offset(x = particle.x.dp, y = (particle.y + yOffset).dp)
                    .size(particle.size.dp)
                    .background(Color.Blue.copy(alpha = 0.1f), CircleShape)
            )
        }
    }
}

data class RandomParticle(
    val x: Int = Random.nextInt(50, 350),
    val y: Int = Random.nextInt(100, 700),
    val size: Int = Random.nextInt(20, 40),
    val duration: Int = Random.nextInt(3000, 6000)
)

@Composable
fun BouncyButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    backgroundColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed) 0.92f else 1f, label = "button_scale")

    Button(
        onClick = onClick,
        interactionSource = interactionSource,
        colors = ButtonColors(
            containerColor = Color.Transparent, 
            contentColor = Color.White, 
            disabledContainerColor = Color.Gray, 
            disabledContentColor = Color.White
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .scale(scale)
            .height(55.dp)
            .shadow(10.dp, CircleShape, spotColor = backgroundColor.copy(alpha = 0.5f))
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(backgroundColor, backgroundColor.copy(alpha = 0.8f))
                ),
                shape = CircleShape
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = Color.White
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp
                ),
                color = Color.White
            )
        }
    }
}
