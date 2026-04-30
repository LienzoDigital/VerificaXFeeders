package com.lienzodigital.verificadorxfeeders

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import com.lienzodigital.verificadorxfeeders.ui.theme.VerificadorXFeedersTheme
import com.utsman.osmandcompose.OpenStreetMap
import com.utsman.osmandcompose.rememberCameraState
import org.osmdroid.config.Configuration
import org.osmdroid.util.GeoPoint

import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.lienzodigital.verificadorxfeeders.ui.screens.MainScreen
import com.lienzodigital.verificadorxfeeders.ui.screens.MeasureScreen
import com.lienzodigital.verificadorxfeeders.ui.screens.SavedResultsScreen
import com.lienzodigital.verificadorxfeeders.ui.screens.SiteDataScreen
import com.lienzodigital.verificadorxfeeders.ui.screens.SplashScreen
import dagger.hilt.android.AndroidEntryPoint

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect

import androidx.compose.material3.*
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.currentBackStackEntryAsState

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        Configuration.getInstance().userAgentValue = packageName

        enableEdgeToEdge()
        setContent {
            VerificadorXFeedersTheme {
                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) { }

                LaunchedEffect(Unit) {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.READ_PHONE_STATE
                        )
                    )
                }

                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                Scaffold(
                    bottomBar = {
                        if (currentRoute != Screen.Splash.route) {
                            NavigationBar(containerColor = Color.White) {
                                NavigationBarItem(
                                    selected = currentRoute == Screen.SiteData.route,
                                    onClick = { 
                                        navController.navigate(Screen.SiteData.route) {
                                            popUpTo(Screen.Main.route) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    label = { Text("INGRESAR", fontSize = 10.sp) },
                                    icon = { Icon(Icons.Default.EditNote, contentDescription = null) }
                                )
                                NavigationBarItem(
                                    selected = currentRoute == Screen.Measure.route,
                                    onClick = { 
                                        navController.navigate(Screen.Measure.route) {
                                            popUpTo(Screen.Main.route) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    label = { Text("MEDIR", fontSize = 10.sp) },
                                    icon = { Icon(Icons.Default.Explore, contentDescription = null) }
                                )
                                NavigationBarItem(
                                    selected = currentRoute == Screen.SavedResults.route,
                                    onClick = { 
                                        navController.navigate(Screen.SavedResults.route) {
                                            popUpTo(Screen.Main.route) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    label = { Text("RESULTADOS", fontSize = 10.sp) },
                                    icon = { Icon(Icons.Default.History, contentDescription = null) }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Screen.Splash.route,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable(Screen.Splash.route) {
                            SplashScreen(onTimeout = {
                                navController.navigate(Screen.Main.route) {
                                    popUpTo(Screen.Splash.route) { inclusive = true }
                                }
                            })
                        }
                        composable(Screen.Main.route) {
                            MainScreen(
                                onNavigateToSiteData = { navController.navigate(Screen.SiteData.route) },
                                onNavigateToMeasure = { navController.navigate(Screen.Measure.route) },
                                onNavigateToSavedResults = { navController.navigate(Screen.SavedResults.route) }
                            )
                        }
                        composable(Screen.SiteData.route) {
                            SiteDataScreen(onBack = { navController.popBackStack() })
                        }
                        composable(Screen.Measure.route) {
                            MeasureScreen(onBack = { navController.popBackStack() })
                        }
                        composable(Screen.SavedResults.route) {
                            SavedResultsScreen(onBack = { navController.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}