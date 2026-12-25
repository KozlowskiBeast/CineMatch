package com.example.myapplication.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.ui.unit.dp
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth >= 720.dp && maxHeight >= 420.dp
            val show = currentRoute?.startsWith("detail") != true
            val posterHost = androidx.compose.runtime.remember { androidx.compose.material3.SnackbarHostState() }
            Scaffold(
                snackbarHost = {
                    androidx.compose.material3.SnackbarHost(posterHost) { data ->
                        val status by settings.library.status.collectAsState()
                        androidx.compose.material3.Snackbar(
                            action = data.visuals.actionLabel?.let { label ->
                                @Composable { androidx.compose.material3.TextButton(onClick = data::performAction) {
                                    Text(label, color = androidx.compose.material3.MaterialTheme.colorScheme.inversePrimary)
                                } }
                            }
                        ) {
                            Column {
                                Text(data.visuals.message)
                                if (data.visuals.actionLabel != null && settings.library.owner != null) {
                                    Text(status.message, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                },
                bottomBar = { if (show && !wide) Destinations(navController, false) }
            ) { padding ->
                Row(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
                    if (show && wide) Destinations(navController, true)
                    Box(Modifier.weight(1f)) {
                        androidx.compose.runtime.CompositionLocalProvider(
                            com.example.myapplication.ui.components.LocalPosterHost provides posterHost
                        ) {
                            NavHostContainer(navController, PaddingValues(0.dp), settings)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Destinations(navController: NavHostController, rail: Boolean) {
    val items = listOf(
        BottomNavItem.Search,
        BottomNavItem.Match,
        BottomNavItem.History,
        BottomNavItem.Settings
    )
    
    val entry by navController.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    fun select(item: BottomNavItem) {
        if (current == item.route) {
            if (item == BottomNavItem.Search) entry?.savedStateHandle?.set("refreshDiscover", true)
            return
        }
        navController.navigate(item.route) {
            popUpTo(navController.graph.startDestinationId) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val color = MaterialTheme.colorScheme.surfaceContainer
    if (rail) {
        NavigationRail(containerColor = color, modifier = Modifier.width(104.dp)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(top = 20.dp),
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items.forEach { item ->
                    NavigationRailItem(selected = current == item.route, onClick = { select(item) },
                        icon = { Icon(item.icon, null) }, label = { Text(item.title) })
                }
            }
        }
    } else {
        NavigationBar(containerColor = color) {
            items.forEach { item ->
                NavigationBarItem(selected = current == item.route, onClick = { select(item) },
                    icon = { Icon(item.icon, null) },
                    label = { Text(item.title, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) })
            }
        }
    }
}

@Composable
fun NavHostContainer(navController: NavHostController, innerPadding: PaddingValues, settings: com.example.myapplication.ui.viewmodel.SettingsViewModel) {
    val discovery: com.example.myapplication.ui.viewmodel.SearchViewModel = hiltViewModel()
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
                viewModel = discovery,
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
            SettingsScreen(settings, discovery)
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
