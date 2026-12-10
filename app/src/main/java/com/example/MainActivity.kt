package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Accessible
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.LourdesViewModel
import com.example.ui.screens.AuditSettingsScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.PlacesScreen
import com.example.ui.screens.RoutesScreen
import com.example.ui.theme.LourdesAPeTheme

private object AppRoutes {
  const val MAP = "map"
  const val ROUTES = "routes"
  const val PLACES = "places"
  const val AUDIT = "audit"
}

private data class NavTab(
  val route: String,
  val labelRes: Int,
  val icon: ImageVector,
  val testTag: String,
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      LourdesAPeApp()
    }
  }
}

@Composable
fun LourdesAPeApp(viewModel: LourdesViewModel = viewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val prefs = uiState.preferences
  val darkTheme = prefs.darkThemeOverride ?: isSystemInDarkTheme()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(uiState.statusMessage) {
    val msg = uiState.statusMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearStatusMessage()
    }
  }

  LourdesAPeTheme(
    darkTheme = darkTheme,
    highContrast = prefs.highContrast,
    largeTextScale = prefs.largeTextScale,
    largeTouchTargets = prefs.largeTouchTargets,
  ) {
    val navController = rememberNavController()
    val tabs = remember {
      listOf(
        NavTab(AppRoutes.MAP, R.string.nav_map, Icons.Filled.Map, "tab_map"),
        NavTab(AppRoutes.ROUTES, R.string.nav_routes, Icons.Filled.Directions, "tab_routes"),
        NavTab(AppRoutes.PLACES, R.string.nav_places, Icons.AutoMirrored.Filled.List, "tab_places"),
        NavTab(AppRoutes.AUDIT, R.string.nav_audit, Icons.Filled.Analytics, "tab_audit"),
      )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    fun navigateToTab(route: String) {
      navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
          saveState = true
        }
        launchSingleTop = true
        restoreState = true
      }
    }

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        NavigationBar(windowInsets = WindowInsets.navigationBars) {
          tabs.forEach { tab ->
            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
            val label = stringResource(tab.labelRes)
            NavigationBarItem(
              selected = selected,
              onClick = { navigateToTab(tab.route) },
              icon = { Icon(tab.icon, contentDescription = label) },
              label = { Text(label) },
              modifier = Modifier.testTag(tab.testTag),
            )
          }
        }
      },
    ) { innerPadding ->
      NavHost(
        navController = navController,
        startDestination = AppRoutes.MAP,
      ) {
        composable(AppRoutes.MAP) {
          MapScreen(
            uiState = uiState,
            viewModel = viewModel,
            contentPadding = innerPadding,
          )
        }
        composable(AppRoutes.ROUTES) {
          RoutesScreen(
            uiState = uiState,
            viewModel = viewModel,
            onOpenOnMap = { navigateToTab(AppRoutes.MAP) },
            contentPadding = innerPadding,
          )
        }
        composable(AppRoutes.PLACES) {
          PlacesScreen(
            uiState = uiState,
            viewModel = viewModel,
            onShowOnMap = { navigateToTab(AppRoutes.MAP) },
            contentPadding = innerPadding,
          )
        }
        composable(AppRoutes.AUDIT) {
          AuditSettingsScreen(
            uiState = uiState,
            viewModel = viewModel,
            contentPadding = innerPadding,
          )
        }
      }
    }
  }
}
