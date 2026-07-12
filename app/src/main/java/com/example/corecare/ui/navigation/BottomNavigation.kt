package com.example.corecare.ui.navigation

import android.annotation.SuppressLint
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.example.corecare.navigation.Screen
import com.example.corecare.ui.theme.LocalCoreCareColors

/**
 * Bottom navigation destinations
 */
sealed class BottomNavItem(
    val route: String,
    val icon: ImageVector,
    val label: String
) {
    object Home : BottomNavItem(
        route = Screen.Home.route,
        icon = Icons.Default.Home,
        label = "Home"
    )
    
    object History : BottomNavItem(
        route = Screen.History.route,
        icon = Icons.Default.Schedule,
        label = "History"
    )
    
    object Profile : BottomNavItem(
        route = "user_details/{userId}?initialEditMode={initialEditMode}",
        icon = Icons.Default.Person,
        label = "Profile"
    )
}

/**
 * Bottom Navigation Bar Component - Redesigned as Floating Liquid Tab Bar
 */
@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun BottomNavigationBar(
    navController: NavController,
    currentRoute: String?,
    userId: Int
) {
    val coreCareColors = LocalCoreCareColors.current
    val items = listOf(
        BottomNavItem.Home,
        BottomNavItem.History,
        BottomNavItem.Profile
    )
    
    // Determine the selected index
    val selectedIndex = remember(currentRoute) {
        items.indexOfFirst { item ->
            when (item) {
                is BottomNavItem.Home -> currentRoute == Screen.Home.route
                is BottomNavItem.History -> currentRoute == Screen.History.route
                is BottomNavItem.Profile -> currentRoute?.startsWith("user_details") == true || currentRoute == Screen.UserDetails.route
                else -> currentRoute == item.route
            }
        }
    }.coerceAtLeast(0)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 24.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Floating Container with Glass Backdrop
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .shadow(
                    elevation = 25.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = Color(0xFF3D8CFF).copy(alpha = 0.2f),
                    spotColor = Color(0xFF3D8CFF).copy(alpha = 0.5f)
                ),
            shape = RoundedCornerShape(28.dp),
            color = coreCareColors.cardBackground.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = if (coreCareColors.isDark) 0.05f else 0.4f))
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val maxWidth = maxWidth
                val itemWidth = maxWidth / items.size
                
                // Dynamic Liquid Indicator (Stretching Blob)
                val indicatorOffset by animateDpAsState(
                    targetValue = itemWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.75f,
                        stiffness = 250f // Medium-Low stiffness for "heavy" liquid feel
                    ),
                    label = "indicator"
                )

                // Scaling effect for when it moves
                val blobScaleX by animateFloatAsState(
                    targetValue = 1f,
                    animationSpec = spring(0.6f, Spring.StiffnessLow),
                    label = "stretch"
                )

                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(itemWidth)
                        .fillMaxHeight()
                        .padding(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF3D8CFF),
                                        Color(0xFF0056D2)
                                    )
                                )
                            )
                            .shadow(12.dp, RoundedCornerShape(22.dp), spotColor = Color(0xFF3D8CFF).copy(alpha = 0.6f))
                    )
                }

                // Interactive Icons Row
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { index, item ->
                        val isSelected = index == selectedIndex
                        
                        // Animated properties for internal elements
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.25f else 1f,
                            animationSpec = spring(0.5f, 300f),
                            label = "iconScale"
                        )
                        
                        val iconAlpha by animateFloatAsState(
                            targetValue = if (isSelected) 1f else 0.5f,
                            animationSpec = tween(300),
                            label = "alpha"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (!isSelected) {
                                        when (item) {
                                            is BottomNavItem.Home -> navController.navigate(Screen.Home.route) {
                                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                            is BottomNavItem.Profile -> navController.navigate(Screen.UserDetails.createRoute(userId, initialEditMode = false)) {
                                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                            is BottomNavItem.History -> navController.navigate(Screen.History.route) {
                                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                            else -> navController.navigate(item.route) {
                                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = if (isSelected) Color.White else coreCareColors.textSecondary.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .size(24.dp)
                                        .scale(iconScale)
                                )
                                
                                AnimatedVisibility(
                                    visible = isSelected,
                                    enter = fadeIn() + expandVertically() + scaleIn(initialScale = 0.8f),
                                    exit = fadeOut() + shrinkVertically() + scaleOut()
                                ) {
                                    Text(
                                        text = item.label,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.2.sp,
                                        modifier = Modifier.padding(top = 4.dp)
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

// Helper for liquid scale effect
@Composable
fun Modifier.scaleAnimation(selectedIndex: Int): Modifier {
    val scale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "liquidScale"
    )
    return this.then(Modifier) // Can be extended for actual liquid distortion
}

/**
 * Version of Bottom Navigation for HorizontalPager (MainScreen)
 */
@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun MainBottomNavigationBar(
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit
) {
    val coreCareColors = LocalCoreCareColors.current
    val items = listOf(
        BottomNavItem.Home,
        BottomNavItem.History,
        BottomNavItem.Profile
    )
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 24.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Floating Container with Glass Backdrop
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .shadow(
                    elevation = 25.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = Color(0xFF3D8CFF).copy(alpha = 0.2f),
                    spotColor = Color(0xFF3D8CFF).copy(alpha = 0.5f)
                ),
            shape = RoundedCornerShape(28.dp),
            color = coreCareColors.cardBackground.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = if (coreCareColors.isDark) 0.05f else 0.4f))
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val maxWidth = maxWidth
                val itemWidth = maxWidth / items.size
                
                // Dynamic Liquid Indicator (Stretching Blob)
                val indicatorOffset by animateDpAsState(
                    targetValue = itemWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.75f,
                        stiffness = 250f 
                    ),
                    label = "indicator"
                )

                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(itemWidth)
                        .fillMaxHeight()
                        .padding(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF3D8CFF),
                                        Color(0xFF0056D2)
                                    )
                                )
                            )
                            .shadow(12.dp, RoundedCornerShape(22.dp), spotColor = Color(0xFF3D8CFF).copy(alpha = 0.6f))
                    )
                }

                // Interactive Icons Row
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { index, item ->
                        val isSelected = index == selectedIndex
                        
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.25f else 1f,
                            animationSpec = spring(0.5f, 300f),
                            label = "iconScale"
                        )
                        
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    onItemSelected(index)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = if (isSelected) Color.White else coreCareColors.textSecondary.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .size(24.dp)
                                        .scale(iconScale)
                                )
                                
                                AnimatedVisibility(
                                    visible = isSelected,
                                    enter = fadeIn() + expandVertically() + scaleIn(initialScale = 0.8f),
                                    exit = fadeOut() + shrinkVertically() + scaleOut()
                                ) {
                                    Text(
                                        text = item.label,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.2.sp,
                                        modifier = Modifier.padding(top = 4.dp)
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
