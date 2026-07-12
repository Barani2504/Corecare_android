package com.example.corecare.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.corecare.data.UserManager
import com.example.corecare.ui.screens.auth.ContentScreen
import com.example.corecare.ui.screens.auth.LoginScreen
import com.example.corecare.ui.screens.auth.RegistrationScreen
import com.example.corecare.ui.screens.auth.ForgotPasswordScreen
import com.example.corecare.ui.screens.home.HomeScreen
import com.example.corecare.ui.navigation.BottomNavigationBar

/**
 * Navigation routes for the app
 */
sealed class Screen(val route: String) {
    object Content : Screen("content")
    object Login : Screen("login")
    object Registration : Screen("registration")
    object ForgotPassword : Screen("forgot_password")
    object Home : Screen("main/0")
    object History : Screen("main/1")
    object Profile : Screen("main/2")
    object Main : Screen("main/{page}") {
        fun createRoute(page: Int) = "main/$page"
    }

    object HeartRateCheck : Screen("heart_rate_check")
    object BloodPressure : Screen("blood_pressure")
    object Weight : Screen("weight")
    object MoodWellness : Screen("mood_wellness")
    object AIAssistant : Screen("ai_assistant")
    object Breathe : Screen("breathe")

    object UserDetails : Screen("user_details/{userId}?initialEditMode={initialEditMode}") {
        fun createRoute(userId: Int, initialEditMode: Boolean = false) = 
            "user_details/$userId?initialEditMode=$initialEditMode"
    }
    object Logout : Screen("logout")
    object DetailedReport : Screen("detailed_report/{userId}/{timeFrame}") {
        fun createRoute(userId: Int, timeFrame: String) = "detailed_report/$userId/$timeFrame"
    }
    object ExportReport : Screen("export_report/{userId}/{timeFrame}") {
        fun createRoute(userId: Int, timeFrame: String) = "export_report/$userId/$timeFrame"
    }
}

/**
 * Main navigation graph for Core Care app
 */
@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val userManager = UserManager.getInstance(context)
    val isLoggedIn by userManager.isLoggedInFlow.collectAsState(initial = false)
    
    // Determine start destination based on login state
    val startDestination = if (isLoggedIn) Screen.Home.route else Screen.Content.route
    
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        // Welcome/Content Screen
        composable(Screen.Content.route) {
            ContentScreen(
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Content.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Registration.route)
                }
            )
        }
        
        // Login Screen
        composable(Screen.Login.route) {
            LoginScreen(
                onNavigateToRegister = {
                    navController.navigate(Screen.Registration.route)
                },
                onNavigateToForgotPassword = {
                    navController.navigate(Screen.ForgotPassword.route)
                },
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        
        // Registration Screen
        composable(Screen.Registration.route) {
            RegistrationScreen(
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Registration.route) { inclusive = true }
                    }
                },
                onNavigateToUserDetails = { userId ->
                    // Navigate to UserDetailsView after successful registration with edit mode enabled
                    navController.navigate(Screen.UserDetails.createRoute(userId, initialEditMode = true)) {
                        popUpTo(Screen.Registration.route) { inclusive = true }
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        
        // Forgot Password Screen
        composable(Screen.ForgotPassword.route) {
            ForgotPasswordScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        
        // Consolidated Main Screen with HorizontalPager for Home, History, and Profile
        composable(
            route = Screen.Main.route,
            arguments = listOf(
                androidx.navigation.navArgument("page") { 
                    type = androidx.navigation.NavType.IntType
                    defaultValue = 0 
                }
            )
        ) { backStackEntry ->
            val page = backStackEntry.arguments?.getInt("page") ?: 0
            com.example.corecare.ui.screens.MainScreen(
                navController = navController,
                initialPage = page
            )
        }
        
        // Retain individual routes for backward compatibility/direct navigation if needed
        // but they all point to MainScreen now via the routes defined in Screen object
        // NOTE: Screen.Home.route is now "main/0", etc.

        
       // TODO: Add other screens as they are implemented
        // - UserDetailsScreen
        // Heart Rate Check Screen
        composable(Screen.HeartRateCheck.route) {
            val currentUserId by userManager.userIdFlow.collectAsState(initial = 0)
            com.example.corecare.ui.screens.heartrate.HeartRateCheckScreen(
                navController = navController,
                userId = currentUserId ?: 0
            )
        }
        // Weight Screen
        composable(Screen.Weight.route) {
            com.example.corecare.ui.screens.weight.WeightScreen(navController = navController)
        }
        
        
        // Blood Pressure Screen
        composable(Screen.BloodPressure.route) {
            com.example.corecare.ui.screens.bloodpressure.BloodPressureScreen(navController = navController)
        }
        
        // AI Assistant Screen
        composable(Screen.AIAssistant.route) {
            com.example.corecare.ui.screens.ai.AIAssistantScreen(
                onNavigateToBreathe = {
                    navController.navigate(Screen.Breathe.route)
                },
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                }
            )
        }
        
        // Breathe Screen
        composable(Screen.Breathe.route) {
            com.example.corecare.ui.screens.breathe.BreatheScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onSessionComplete = {
                    // Optional: Track session completion
                }
            )
        }
        
        // History Screen is now part of MainScreen (main/1)

        
        // Mood Wellness Screen
        composable(Screen.MoodWellness.route) {
            com.example.corecare.ui.screens.mood.MoodWellnessScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                }
            )
        }
        
        // Logout Screen
        composable(Screen.Logout.route) {
            com.example.corecare.ui.screens.profile.LogoutScreen(
                navController = navController
            )
        }
        
        // Detailed Report Screen
        composable(
            route = Screen.DetailedReport.route,
            arguments = listOf(
                androidx.navigation.navArgument("userId") { type = androidx.navigation.NavType.IntType },
                androidx.navigation.navArgument("timeFrame") { type = androidx.navigation.NavType.StringType }
            )
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getInt("userId") ?: 0
            val timeFrameStr = backStackEntry.arguments?.getString("timeFrame") ?: "WEEKLY"
            val timeFrame = com.example.corecare.data.models.TimeFrame.valueOf(timeFrameStr)
            
            com.example.corecare.ui.screens.history.DetailedReportScreen(
                userId = userId,
                initialTimeFrame = timeFrame,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        // Export Report Screen
        composable(
            route = Screen.ExportReport.route,
            arguments = listOf(
                androidx.navigation.navArgument("userId") { type = androidx.navigation.NavType.IntType },
                androidx.navigation.navArgument("timeFrame") { type = androidx.navigation.NavType.StringType }
            )
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getInt("userId") ?: 0
            val timeFrameStr = backStackEntry.arguments?.getString("timeFrame") ?: "WEEKLY"
            val timeFrame = com.example.corecare.data.models.TimeFrame.valueOf(timeFrameStr)
            
            com.example.corecare.ui.screens.history.ExportReportScreen(
                userId = userId,
                initialTimeFrame = timeFrame,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
