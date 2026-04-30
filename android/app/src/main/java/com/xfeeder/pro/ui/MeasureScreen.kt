package com.xfeeder.pro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MeasureScreen(navController: androidx.navigation.NavController) {
    var isMeasuring by remember { mutableStateOf(false) }
    var showStatusMessage by remember { mutableStateOf<Pair<String, Color>?>(null) }
    val scope = rememberCoroutineScope()
    
    // Simulación de datos (En una app real esto vendría de un ViewModel con CellScanner)
    val siteLatLng = LatLng(-34.6037, -58.3816)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(siteLatLng, 17f)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().background(Color(0xFF050508))) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Text("←", color = Color.White, fontSize = 24.sp)
                }
                
                Row {
                    Button(
                        onClick = { isMeasuring = true },
                        enabled = !isMeasuring,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00f2ff))
                    ) {
                        Text("Iniciar", color = Color.Black)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { 
                            isMeasuring = false
                            // Aquí se activaría la lógica de validación
                            scope.launch {
                                showStatusMessage = "PASS" to Color(0xFF00FF88)
                                delay(3000)
                                showStatusMessage = null
                            }
                        },
                        enabled = isMeasuring,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                    ) {
                        Text("Finalizar")
                    }
                }
            }

            // Map
            GoogleMap(
                modifier = Modifier.weight(1f),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(mapType = MapType.SATELLITE),
                uiSettings = MapUiSettings(zoomControlsEnabled = false)
            ) {
                // Aquí se dibujan los puntos del recorrido y los sectores
                Marker(
                    state = MarkerState(position = siteLatLng),
                    title = "Sitio de Referencia"
                )
            }

            // Footer
            Button(
                onClick = { /* Reiniciar medición */ },
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)
            ) {
                Text("Reiniciar medición")
            }
        }

        // Overlay de Status (PASS/ERROR)
        showStatusMessage?.let { (text, color) ->
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    color = color,
                    fontSize = 72.sp,
                    style = MaterialTheme.typography.displayLarge
                )
            }
        }
    }
}
