package com.xfeeder.pro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.*
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            XFeederTheme {
                MainNavigation()
            }
        }
    }
}

@Composable
fun MainNavigation() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "splash") {
        composable("splash") { SplashScreen(navController) }
        composable("main") { MainMenu(navController) }
        composable("config") { SiteConfigScreen(navController) }
        composable("measure") { MeasureScreen(navController) }
        composable("results") { ResultsScreen(navController) }
    }
}

@Composable
fun SplashScreen(navController: androidx.navigation.NavController) {
    LaunchedEffect(Unit) {
        delay(2000)
        navController.navigate("main") { popUpTo("splash") { inclusive = true } }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050508)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "XFEEDER", 
                fontSize = 42.sp, 
                fontWeight = FontWeight.ExtraBold, 
                color = Color.White,
                letterSpacing = 4.sp
            )
            Text(
                "PRO", 
                fontSize = 18.sp, 
                color = Color(0xFF00f2ff), 
                fontWeight = FontWeight.Light
            )
        }
    }
}

@Composable
fun MainMenu(navController: androidx.navigation.NavController) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050508))
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Bienvenido", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text("Sistema de Verificación de RF", color = Color.Gray, modifier = Modifier.padding(bottom = 40.dp))

        MenuButton("Ingresar datos del sitio", onClick = { navController.navigate("config") })
        Spacer(modifier = Modifier.height(16.dp))
        MenuButton("Medir", onClick = { navController.navigate("measure") })
        Spacer(modifier = Modifier.height(16.dp))
        MenuButton("Resultados guardados", isSecondary = true, onClick = { navController.navigate("results") })
    }
}

@Composable
fun MenuButton(text: String, isSecondary: Boolean = false, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(64.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isSecondary) Color.DarkGray else Color(0xFF00f2ff),
            contentColor = if (isSecondary) Color.White else Color.Black
        ),
        shape = MaterialTheme.shapes.medium
    ) {
        Text(text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun XFeederTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF00f2ff),
            background = Color(0xFF050508),
            surface = Color(0xFF121214)
        ),
        content = content
    )
}
