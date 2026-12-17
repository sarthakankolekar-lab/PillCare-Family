package com.pillcare.family

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pillcare.family.alarm.NotificationHelper
import com.pillcare.family.data.datastore.AppSettings
import com.pillcare.family.ui.navigation.BottomNavDestination
import com.pillcare.family.ui.screens.FamilyScreen
import com.pillcare.family.ui.screens.HistoryScreen
import com.pillcare.family.ui.screens.HomeScreen
import com.pillcare.family.ui.screens.MedicinesScreen
import com.pillcare.family.ui.screens.SettingsScreen
import com.pillcare.family.ui.theme.PillCareFamilyTheme
import com.pillcare.family.ui.viewmodel.AppViewModelFactory
import com.pillcare.family.ui.viewmodel.FamilyViewModel
import com.pillcare.family.ui.viewmodel.HistoryViewModel
import com.pillcare.family.ui.viewmodel.HomeViewModel
import com.pillcare.family.ui.viewmodel.MedicinesViewModel
import com.pillcare.family.ui.viewmodel.SettingsViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as PillCareApplication
        val factory = AppViewModelFactory(app)

        setContent {
            val settings by app.settingsRepository.settingsFlow.collectAsStateWithLifecycle(
                initialValue = AppSettings()
            )

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !NotificationHelper.hasNotificationPermission(this@MainActivity)
                ) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            PillCareFamilyTheme(themeMode = settings.themeMode) {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                val homeViewModel: HomeViewModel = viewModel(factory = factory)
                val familyViewModel: FamilyViewModel = viewModel(factory = factory)
                val medicinesViewModel: MedicinesViewModel = viewModel(factory = factory)
                val historyViewModel: HistoryViewModel = viewModel(factory = factory)
                val settingsViewModel: SettingsViewModel = viewModel(factory = factory)

                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            BottomNavDestination.entries.forEach { destination ->
                                val icon = when (destination) {
                                    BottomNavDestination.HOME -> Icons.Default.Home
                                    BottomNavDestination.FAMILY -> Icons.Default.Person
                                    BottomNavDestination.MEDICINES -> Icons.Default.List
                                    BottomNavDestination.HISTORY -> Icons.Default.DateRange
                                    BottomNavDestination.SETTINGS -> Icons.Default.Settings
                                }
                                NavigationBarItem(
                                    selected = currentRoute == destination.route,
                                    onClick = {
                                        navController.navigate(destination.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(icon, contentDescription = destination.label) },
                                    label = { Text(destination.label) }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = BottomNavDestination.HOME.route,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable(BottomNavDestination.HOME.route) {
                            HomeScreen(viewModel = homeViewModel)
                        }
                        composable(BottomNavDestination.FAMILY.route) {
                            FamilyScreen(viewModel = familyViewModel)
                        }
                        composable(BottomNavDestination.MEDICINES.route) {
                            MedicinesScreen(viewModel = medicinesViewModel)
                        }
                        composable(BottomNavDestination.HISTORY.route) {
                            HistoryScreen(viewModel = historyViewModel)
                        }
                        composable(BottomNavDestination.SETTINGS.route) {
                            SettingsScreen(viewModel = settingsViewModel)
                        }
                    }
                }
            }
        }
    }
}
