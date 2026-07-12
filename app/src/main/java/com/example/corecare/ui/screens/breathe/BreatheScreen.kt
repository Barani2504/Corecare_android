package com.example.corecare.ui.screens.breathe

import com.example.corecare.R
import android.media.MediaPlayer
import android.util.Log
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay

// ─── Breathing Phases ──────────────────────────────────────────────────────────
enum class BreathingPhase(val label: String, val durationSec: Int, val color: Color) {
    BREATHE_IN("Breathe In", 4, Color(0xFF81D4FA)),
    HOLD_IN("Hold", 2, Color(0xFFCE93D8)),
    BREATHE_OUT("Breathe Out", 4, Color(0xFF80CBC4)),
    HOLD_OUT("Rest", 2, Color(0xFFA5D6A7))
}

private val PHASES = listOf(
    BreathingPhase.BREATHE_IN,
    BreathingPhase.HOLD_IN,
    BreathingPhase.BREATHE_OUT,
    BreathingPhase.HOLD_OUT
)

private const val TOTAL_CYCLE = 12 // 4+2+4+2
private const val TOTAL_SECONDS = 300

fun formatTime(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%d:%02d".format(m, s)
}

// ─── Main Screen ───────────────────────────────────────────────────────────────
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun BreatheScreen(
    onNavigateBack: () -> Unit,
    onSessionComplete: () -> Unit = {}
) {
    val context = LocalContext.current

    // ── MediaPlayer ──────────────────────────────────────────────────────────
    val mediaPlayer = remember {
        try {
            MediaPlayer.create(context, R.raw.breathing_music)?.apply {
                isLooping = true
                setVolume(0.65f, 0.65f)
                Log.i("BreatheScreen", "MediaPlayer ready")
            }
        } catch (e: Exception) {
            Log.e("BreatheScreen", "MediaPlayer init error", e)
            null
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            Log.d("BreatheScreen", "MediaPlayer released")
        }
    }

    // ── Session State ────────────────────────────────────────────────────────
    var isSessionActive   by remember { mutableStateOf(false) }
    var isPaused          by remember { mutableStateOf(false) }
    var isMuted           by remember { mutableStateOf(false) }
    var timeRemaining     by remember { mutableStateOf(TOTAL_SECONDS) }
    var breathingPhase    by remember { mutableStateOf(BreathingPhase.BREATHE_IN) }
    var phaseProgress     by remember { mutableStateOf(0f) }   // 0..1 within current phase
    var showCompletionDialog by remember { mutableStateOf(false) }
    var showEarlyEndDialog   by remember { mutableStateOf(false) }

    // ── Music Control ────────────────────────────────────────────────────────
    LaunchedEffect(isSessionActive, isPaused, isMuted) {
        mediaPlayer?.let { mp ->
            if (isSessionActive && !isPaused && !isMuted) {
                if (!mp.isPlaying) mp.start()
            } else {
                if (mp.isPlaying) mp.pause()
            }
        }
    }

    // ── Timer + Phase Logic ──────────────────────────────────────────────────
    LaunchedEffect(isSessionActive, isPaused) {
        if (isSessionActive && !isPaused) {
            while (timeRemaining > 0 && isSessionActive) {
                delay(100L) // 10fps precision
                if (!isPaused && isSessionActive) {
                    timeRemaining = (timeRemaining - 0).coerceAtLeast(0)
                }
                // Recalculate phase
                val elapsed = TOTAL_SECONDS - timeRemaining
                val cyclePos = elapsed % TOTAL_CYCLE
                var acc = 0
                for (phase in PHASES) {
                    acc += phase.durationSec
                    if (cyclePos < acc) {
                        breathingPhase = phase
                        val phaseStart = acc - phase.durationSec
                        phaseProgress = (cyclePos - phaseStart).toFloat() / phase.durationSec
                        break
                    }
                }
            }
        }
    }

    // Separate precise 1-second tick for timeRemaining
    LaunchedEffect(isSessionActive, isPaused) {
        if (isSessionActive && !isPaused) {
            while (timeRemaining > 0 && isSessionActive) {
                delay(1000L)
                if (!isPaused && isSessionActive) {
                    timeRemaining--
                }
            }
            if (timeRemaining == 0 && isSessionActive) {
                isSessionActive = false
                mediaPlayer?.let { if (it.isPlaying) it.pause() }
                showCompletionDialog = true
            }
        }
    }

    // ── Continuous Orb Animation ─────────────────────────────────────────────
    val infiniteTrans = rememberInfiniteTransition(label = "orb")
    val orbScale by infiniteTrans.animateFloat(
        initialValue = 0.82f, targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ), label = "orbScale"
    )
    val glowAlpha by infiniteTrans.animateFloat(
        initialValue = 0.25f, targetValue = 0.60f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ), label = "glowAlpha"
    )
    val ringRotation by infiniteTrans.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ), label = "ringRot"
    )

    // Phase color animation
    val targetPhaseColor = if (isSessionActive) breathingPhase.color else Color(0xFF81D4FA)
    val animatedPhaseColor by animateColorAsState(
        targetValue = targetPhaseColor,
        animationSpec = tween(600),
        label = "phaseColor"
    )

    // ── Background ───────────────────────────────────────────────────────────
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0D1B3E),
                        Color(0xFF0F2A56),
                        Color(0xFF1A3D6E),
                        Color(0xFF0A2040)
                    )
                )
            )
    ) {
        // Aurora blobs
        AuroraBackground(animatedPhaseColor)

        // Floating particles
        FloatingParticles()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // ── Top Bar ──────────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Back / Close
                Surface(
                    onClick = {
                        if (isSessionActive) showEarlyEndDialog = true
                        else {
                            mediaPlayer?.let { if (it.isPlaying) it.pause() }
                            onNavigateBack()
                        }
                    },
                    color = Color.White.copy(alpha = 0.12f),
                    shape = CircleShape,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.ArrowBack, null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Breathing Exercise", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("4-Phase Box Breathing", fontSize = 12.sp, color = Color.White.copy(0.6f))
                }

                // Mute toggle
                Surface(
                    onClick = { isMuted = !isMuted },
                    color = if (isMuted) Color(0xFFEF5350).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.12f),
                    shape = CircleShape,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                            null,
                            tint = if (isMuted) Color(0xFFEF9A9A) else Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.6f))

            // ── Phase Indicator Dots ──────────────────────────────────────────
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 20.dp)
            ) {
                PHASES.forEach { phase ->
                    val isActive = breathingPhase == phase && isSessionActive
                    val dotColor by animateColorAsState(
                        if (isActive) phase.color else Color.White.copy(0.25f), label = "dot"
                    )
                    val dotSize by animateDpAsState(
                        if (isActive) 10.dp else 6.dp,
                        animationSpec = spring(Spring.DampingRatioMediumBouncy),
                        label = "dotSize"
                    )
                    Box(
                        modifier = Modifier
                            .size(dotSize)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }

            // ── Breathing Orb ─────────────────────────────────────────────────
            Box(
                modifier = Modifier.size(300.dp),
                contentAlignment = Alignment.Center
            ) {
                // Outer glow rings
                repeat(3) { i ->
                    Box(
                        modifier = Modifier
                            .size(300.dp)
                            .scale(if (isSessionActive) orbScale + i * 0.12f else 1f + i * 0.05f)
                            .alpha(if (isSessionActive) glowAlpha / (i + 1.5f) else 0.08f)
                            .clip(CircleShape)
                            .background(animatedPhaseColor)
                            .blur(8.dp)
                    )
                }

                // Progress arc ring (Canvas)
                androidx.compose.foundation.Canvas(
                    modifier = Modifier.size(280.dp)
                ) {
                    val strokeWidth = 8.dp.toPx()
                    val inset = strokeWidth / 2
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    val topLeft = Offset(inset, inset)

                    // Track
                    drawArc(
                        color = Color.White.copy(alpha = 0.12f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(strokeWidth, cap = StrokeCap.Round)
                    )

                    // Progress
                    val progress = if (TOTAL_SECONDS > 0) (TOTAL_SECONDS - timeRemaining) / TOTAL_SECONDS.toFloat() else 0f
                    if (progress > 0f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(animatedPhaseColor.copy(0.4f), animatedPhaseColor)
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }

                // Core orb
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .scale(if (isSessionActive) orbScale else 1f)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    animatedPhaseColor.copy(alpha = 0.5f),
                                    animatedPhaseColor.copy(alpha = 0.25f),
                                    Color(0xFF1565C0).copy(alpha = 0.4f),
                                    Color.Transparent
                                )
                            )
                        )
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(
                                listOf(animatedPhaseColor.copy(0.9f), Color.White.copy(0.4f))
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        // Lung icon with gentle pulse
                        Icon(
                            imageVector = Icons.Default.Air,
                            contentDescription = null,
                            tint = Color.White.copy(0.85f),
                            modifier = Modifier
                                .size(36.dp)
                                .scale(if (isSessionActive) orbScale else 1f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        // Phase label
                        AnimatedContent(
                            targetState = if (isSessionActive) breathingPhase.label else "Ready",
                            transitionSpec = {
                                (fadeIn(tween(400)) + slideInVertically { it / 3 })
                                    .togetherWith(fadeOut(tween(250)) + slideOutVertically { -it / 3 })
                            },
                            label = "phaseLabel"
                        ) { label ->
                            Text(
                                text = label,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // ── Timer + Progress ──────────────────────────────────────────────
            Text(
                text = formatTime(timeRemaining),
                fontSize = 52.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isSessionActive)
                    "${((TOTAL_SECONDS - timeRemaining) * 100 / TOTAL_SECONDS)}% complete"
                else
                    "5 min session",
                fontSize = 14.sp,
                color = Color.White.copy(0.65f),
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Slim progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(0.15f))
            ) {
                val progFraction = (TOTAL_SECONDS - timeRemaining) / TOTAL_SECONDS.toFloat()
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progFraction.coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            Brush.horizontalGradient(listOf(animatedPhaseColor.copy(0.7f), animatedPhaseColor))
                        )
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // ── Glassmorphism Control Panel ───────────────────────────────────
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 32.dp),
                shape = RoundedCornerShape(28.dp),
                color = Color.White.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, Color.White.copy(0.18f)),
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 20.dp, horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isSessionActive) {
                        // ── START ──
                        Button(
                            onClick = {
                                timeRemaining = TOTAL_SECONDS
                                breathingPhase = BreathingPhase.BREATHE_IN
                                phaseProgress = 0f
                                isPaused = false
                                isSessionActive = true
                            },
                            modifier = Modifier.fillMaxWidth().height(58.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, null, tint = Color(0xFF0D47A1), modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Start Session", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0D47A1))
                        }
                    } else {
                        // ── PAUSE / RESUME ──
                        ControlFab(
                            icon = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            label = if (isPaused) "Resume" else "Pause",
                            bgColor = Color.White,
                            iconColor = Color(0xFF1565C0),
                            onClick = { isPaused = !isPaused }
                        )

                        // ── RESTART ──
                        ControlFab(
                            icon = Icons.Default.Refresh,
                            label = "Restart",
                            bgColor = Color.White.copy(0.15f),
                            iconColor = Color.White,
                            onClick = {
                                timeRemaining = TOTAL_SECONDS
                                breathingPhase = BreathingPhase.BREATHE_IN
                                phaseProgress = 0f
                                isPaused = false
                            }
                        )

                        // ── STOP ──
                        ControlFab(
                            icon = Icons.Default.Stop,
                            label = "End",
                            bgColor = Color(0xFFB71C1C).copy(0.7f),
                            iconColor = Color.White,
                            onClick = { showEarlyEndDialog = true }
                        )
                    }
                }
            }
        } // Column

        // ── Dialogs ───────────────────────────────────────────────────────────
        if (showCompletionDialog) {
            CompletionDialog(
                onDismiss = {
                    showCompletionDialog = false
                    mediaPlayer?.let { if (it.isPlaying) it.pause() }
                    onSessionComplete()
                    onNavigateBack()
                }
            )
        }

        if (showEarlyEndDialog) {
            EarlyEndDialog(
                onConfirm = {
                    showEarlyEndDialog = false
                    isSessionActive = false
                    mediaPlayer?.let { if (it.isPlaying) it.pause() }
                    onNavigateBack()
                },
                onDismiss = { showEarlyEndDialog = false }
            )
        }
    }
}

// ─── Control FAB ───────────────────────────────────────────────────────────────
@Composable
fun ControlFab(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    bgColor: Color,
    iconColor: Color,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            color = bgColor,
            border = BorderStroke(1.dp, Color.White.copy(0.2f)),
            shadowElevation = 8.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = iconColor, modifier = Modifier.size(28.dp))
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, fontSize = 11.sp, color = Color.White.copy(0.75f), fontWeight = FontWeight.SemiBold)
    }
}

// ─── Aurora Background ──────────────────────────────────────────────────────────
@Composable
fun AuroraBackground(phaseColor: Color) {
    val infiniteTrans = rememberInfiniteTransition(label = "aurora")
    val shift by infiniteTrans.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Reverse),
        label = "auroraShift"
    )
    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
            color = phaseColor.copy(alpha = 0.08f + shift * 0.04f),
            radius = size.width * 0.6f,
            center = Offset(size.width * 0.2f, size.height * 0.2f)
        )
        drawCircle(
            color = Color(0xFF7B1FA2).copy(alpha = 0.06f + shift * 0.03f),
            radius = size.width * 0.5f,
            center = Offset(size.width * 0.85f, size.height * 0.7f)
        )
        drawCircle(
            color = Color(0xFF00897B).copy(alpha = 0.05f + shift * 0.03f),
            radius = size.width * 0.4f,
            center = Offset(size.width * 0.5f, size.height * 0.9f)
        )
    }
}

// ─── Floating Particles ────────────────────────────────────────────────────────
@Composable
fun FloatingParticles() {
    Box(modifier = Modifier.fillMaxSize()) {
        repeat(12) { index ->
            val trans = rememberInfiniteTransition(label = "p$index")
            val offsetY by trans.animateFloat(
                initialValue = 900f, targetValue = -100f,
                animationSpec = infiniteRepeatable(
                    tween((7000..13000).random(), easing = LinearEasing),
                    RepeatMode.Restart
                ), label = "py$index"
            )
            val alpha by trans.animateFloat(
                initialValue = 0f, targetValue = 0.35f,
                animationSpec = infiniteRepeatable(
                    tween(3500, easing = FastOutSlowInEasing),
                    RepeatMode.Reverse
                ), label = "pa$index"
            )
            Box(
                modifier = Modifier
                    .offset(x = ((index * 73 + 20) % 360).dp, y = offsetY.dp)
                    .size((8..18).random().dp)
                    .alpha(alpha)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

// ─── Completion Dialog ─────────────────────────────────────────────────────────
@Composable
fun CompletionDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1B3E))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Gradient header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF1565C0), Color(0xFF0D1B3E))
                            ),
                            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4CAF50).copy(0.2f))
                            .border(2.dp, Color(0xFF4CAF50).copy(0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF81C784), modifier = Modifier.size(40.dp))
                    }
                }

                Column(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Session Complete!", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Excellent work! You've completed your 5-minute breathing session. Your body and mind thank you.",
                        fontSize = 14.sp, color = Color.White.copy(0.65f),
                        textAlign = TextAlign.Center, lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                    ) {
                        Text("Done", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ─── Early End Dialog ──────────────────────────────────────────────────────────
@Composable
fun EarlyEndDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1B3E))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF7B1FA2), Color(0xFF0D1B3E))),
                            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF5350).copy(0.2f))
                            .border(2.dp, Color(0xFFEF5350).copy(0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Warning, null, tint = Color(0xFFEF9A9A), modifier = Modifier.size(32.dp))
                    }
                }

                Column(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("End Session Early?", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "You're doing great — are you sure you want to stop?",
                        fontSize = 14.sp, color = Color.White.copy(0.6f),
                        textAlign = TextAlign.Center, lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, Color.White.copy(0.3f))
                        ) {
                            Text("Keep Going", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                        Button(
                            onClick = onConfirm,
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB71C1C))
                        ) {
                            Text("End", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
