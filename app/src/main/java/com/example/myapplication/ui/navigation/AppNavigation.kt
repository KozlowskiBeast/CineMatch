package com.example.myapplication.ui.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import com.example.myapplication.data.model.MediaType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.findViewTreeLifecycleOwner
import com.example.myapplication.together.TogetherViewModel
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.myapplication.ui.screens.HistoryScreen
import com.example.myapplication.together.TogetherScreen
import com.example.myapplication.ui.screens.MovieDetailScreen
import com.example.myapplication.ui.screens.SearchScreen
import com.example.myapplication.ui.screens.SettingsScreen
import com.example.myapplication.ui.screens.SplashScreen

@Composable
fun AppNavigation(settings: com.example.myapplication.ui.viewmodel.SettingsViewModel) {
    val navController = rememberNavController()
    var showSplash by rememberSaveable { mutableStateOf(true) }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    if (showSplash) {
        SplashScreen(onNavigateToHome = {
            showSplash = false
        })
    } else {
        Scaffold(
            bottomBar = {
                // Ukrywamy bottom bar jeśli jesteśmy na ekranie szczegółów lub ekranie dodawania znajomego
                if (currentRoute?.startsWith("detail") != true) {
                    BottomNavigationBar(navController)
                }
            }
        ) { innerPadding ->
            NavHostContainer(navController = navController, innerPadding = innerPadding, settings = settings)
        }
    }
}

@Composable
fun BottomNavigationBar(navController: NavHostController) {
    val items = listOf(
        BottomNavItem.Search,
        BottomNavItem.Match,
        BottomNavItem.History,
        BottomNavItem.Settings
    )
    
    NavigationBar {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route

        items.forEach { item ->
            NavigationBarItem(
                icon = { Icon(imageVector = item.icon, contentDescription = item.title) },
                label = { Text(text = item.title, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                selected = currentRoute == item.route,
                onClick = {
                    if (item == BottomNavItem.Search && currentRoute == item.route) {
                        navBackStackEntry?.savedStateHandle?.set("refreshDiscover", true)
                    } else navController.navigate(item.route) {
                        popUpTo(navController.graph.startDestinationId) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    }
}

@Composable
fun NavHostContainer(navController: NavHostController, innerPadding: PaddingValues, settings: com.example.myapplication.ui.viewmodel.SettingsViewModel) {
    val social: TogetherViewModel = hiltViewModel()
    val owner = LocalView.current.findViewTreeLifecycleOwner()
    val uid = social.uid
    LaunchedEffect(uid, owner) {
        if (uid != null) owner?.lifecycle?.repeatOnLifecycle(Lifecycle.State.STARTED) {
            social.connect(uid)
        }
    }
    NavHost(
        navController = navController,
        startDestination = BottomNavItem.Search.route,
        modifier = Modifier.padding(innerPadding)
    ) {
        composable(BottomNavItem.Search.route) { entry ->
            val handle = entry.savedStateHandle
            val refresh by handle.getStateFlow("refreshDiscover", false).collectAsState()
            SearchScreen(
                refreshRequested = refresh,
                onRefreshHandled = { handle["refreshDiscover"] = false },
                onMovieClick = { movieId, type ->
                navController.navigate("detail/${type.name}/$movieId")
            })
        }
        composable(BottomNavItem.History.route) {
            HistoryScreen(onMovieClick = { movieId, type ->
                navController.navigate("detail/${type.name}/$movieId")
            })
        }
        composable(BottomNavItem.Match.route) {
            TogetherScreen(vm = social, onMovieClick = { movieId, type ->
                navController.navigate("detail/${type.name}/$movieId")
            })
        }
        composable(BottomNavItem.Settings.route) {
            SettingsScreen(settings)
        }
        composable(
            route = "detail/{type}/{movieId}",
            arguments = listOf(
                navArgument("type") { type = NavType.StringType },
                navArgument("movieId") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val movieId = backStackEntry.arguments?.getInt("movieId") ?: 0
            MovieDetailScreen(
                social = social,
                movieId = movieId,
                type = MediaType.valueOf(requireNotNull(backStackEntry.arguments?.getString("type"))),
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
