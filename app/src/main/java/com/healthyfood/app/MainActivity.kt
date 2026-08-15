package com.healthyfood.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.util.Consumer
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.healthyfood.app.ui.add.AddIngredientScreen
import com.healthyfood.app.ui.foods.FoodLibraryScreen
import com.healthyfood.app.ui.home.HomeScreen
import com.healthyfood.app.ui.reports.ReportsScreen
import com.healthyfood.app.ui.restaurant.RestaurantScreen
import com.healthyfood.app.ui.settings.SettingsScreen
import com.healthyfood.app.ui.theme.HealthyFoodTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HealthyFoodTheme {
                AppRoot(initialIntent = intent)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    companion object {
        const val EXTRA_OPEN = "open"
        const val DEST_ADD = "add"
        const val DEST_RESTAURANT = "restaurant"

        fun openIntent(context: Context, dest: String): Intent {
            return Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_OPEN, dest)
            }
        }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

@Composable
private fun AppRoot(initialIntent: Intent?) {
    val navController = rememberNavController()
    val activity = androidx.compose.ui.platform.LocalContext.current as MainActivity
    var pendingDest by remember { mutableStateOf(initialIntent?.getStringExtra(MainActivity.EXTRA_OPEN)) }

    DisposableEffect(activity) {
        val listener = Consumer<Intent> { incoming ->
            incoming.getStringExtra(MainActivity.EXTRA_OPEN)?.let { pendingDest = it }
        }
        activity.addOnNewIntentListener(listener)
        onDispose { activity.removeOnNewIntentListener(listener) }
    }
    LaunchedEffect(pendingDest) {
        when (pendingDest) {
            MainActivity.DEST_ADD -> navController.navigate("add") { launchSingleTop = true }
            MainActivity.DEST_RESTAURANT -> navController.navigate("restaurant") { launchSingleTop = true }
        }
        if (pendingDest != null) {
            activity.intent.removeExtra(MainActivity.EXTRA_OPEN)
        }
        pendingDest = null
    }

    val tabs = listOf(
        Tab("home", "今日", Icons.Outlined.Home),
        Tab("foods", "食物", Icons.Outlined.Restaurant),
        Tab("reports", "报表", Icons.Outlined.Insights),
        Tab("settings", "设置", Icons.Outlined.Settings),
    )
    val route = navController.currentBackStackEntryAsState().value?.destination?.route
    val hideBar = route == "add" || route == "restaurant"
    Scaffold(
        bottomBar = {
            if (!hideBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(padding),
        ) {
            composable("home") {
                HomeScreen(
                    onAddFood = { navController.navigate("add") },
                    onRestaurant = { navController.navigate("restaurant") },
                )
            }
            composable("foods") { FoodLibraryScreen() }
            composable("reports") { ReportsScreen() }
            composable("settings") { SettingsScreen() }
            composable("add") { AddIngredientScreen(onBack = { navController.popBackStack() }) }
            composable("restaurant") { RestaurantScreen(onBack = { navController.popBackStack() }) }
        }
    }
}
