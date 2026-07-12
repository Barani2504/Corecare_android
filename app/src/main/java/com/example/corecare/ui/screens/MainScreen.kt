package com.example.corecare.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import com.example.corecare.data.UserManager
import com.example.corecare.navigation.Screen
import com.example.corecare.ui.navigation.MainBottomNavigationBar
import com.example.corecare.ui.screens.home.HomeScreen
import com.example.corecare.ui.screens.history.HistoryScreen
import com.example.corecare.ui.screens.profile.UserDetailsScreen
import kotlinx.coroutines.launch

@Composable
fun MainScreen(
    navController: NavHostController,
    initialPage: Int = 0
) {
    val context = LocalContext.current
    val userManager = UserManager.getInstance(context)
    val userId by userManager.userIdFlow.collectAsState(initial = 0)
    val scope = rememberCoroutineScope()
    
    // Define the pages for the bottom navigation
    // 0: Home, 1: History, 2: Profile
    val pagerState = rememberPagerState(initialPage = initialPage) { 3 }
    
    // Sync pager state when initialPage argument changes (e.g. via navigation)
    LaunchedEffect(initialPage) {
        if (pagerState.currentPage != initialPage) {
            pagerState.animateScrollToPage(initialPage)
        }
    }
    
    // Sync pager state with bottom bar selection (handled by passing logic to BottomNavigationBar)
    // Actually, BottomNavigationBar currently uses navController.navigate. 
    // We need to modify it or create a version that works with the pager.
    
    Scaffold(
        bottomBar = {
            // We'll pass a special version or use custom logic for the bottom bar
            // to interact with the pager instead of performing full navigation
            MainBottomNavigationBar(
                selectedIndex = pagerState.currentPage,
                onItemSelected = { index ->
                    scope.launch {
                        pagerState.animateScrollToPage(index)
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues)) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                // Instagram-style swipe navigation
                beyondViewportPageCount = 1
            ) { page ->
                when (page) {
                    0 -> HomeScreen(navController = navController)
                    1 -> HistoryScreen(
                        navController = navController,
                        onNavigateBack = {
                            // If we are in the pager, maybe we go back to Home?
                            scope.launch { pagerState.animateScrollToPage(0) }
                        },
                        onNavigateToHome = {
                            scope.launch { pagerState.animateScrollToPage(0) }
                        }
                    )
                    2 -> UserDetailsScreen(
                        navController = navController,
                        userId = userId ?: 0,
                        initialEditMode = false
                    )
                }
            }
        }
    }
}
