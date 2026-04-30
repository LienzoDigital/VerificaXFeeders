package com.lienzodigital.verificadorxfeeders.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

import androidx.hilt.navigation.compose.hiltViewModel
import com.lienzodigital.verificadorxfeeders.ui.viewmodels.SiteViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteDataScreen(
    onBack: () -> Unit,
    viewModel: SiteViewModel = hiltViewModel()
) {
    var cellId by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf("") }
    var longitude by remember { mutableStateOf("") }
    var sectorCount by remember { mutableStateOf("3") }
    
    val sectors = remember(sectorCount) {
        val count = sectorCount.toIntOrNull() ?: 0
        List(count) { it + 1 }
    }
    
    val azimuths = remember { mutableStateMapOf<Int, String>() }
    val pcis = remember { mutableStateMapOf<Int, String>() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Datos del Sitio") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                OutlinedTextField(
                    value = cellId,
                    onValueChange = { cellId = it },
                    label = { Text("Cell ID") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latitude,
                        onValueChange = { newValue ->
                            // SIN RESTRICCIONES: Acepta todo lo que envíe el teclado
                            // Solo convertimos coma a punto para que el mapa no explote
                            latitude = newValue.replace(',', '.')
                        },
                        label = { Text("Latitud") },
                        placeholder = { Text("-34.5846") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            autoCorrectEnabled = false
                        )
                    )
                    OutlinedTextField(
                        value = longitude,
                        onValueChange = { newValue ->
                            longitude = newValue.replace(',', '.')
                        },
                        label = { Text("Longitud") },
                        placeholder = { Text("-58.4287") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            autoCorrectEnabled = false
                        )
                    )
                }
            }
            
            item {
                val lat = latitude.toDoubleOrNull()
                val lon = longitude.toDoubleOrNull()
                if (lat != null && lon != null) {
                    Card(
                        modifier = Modifier
                            .height(250.dp)
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                            AndroidView(
                                factory = { context ->
                                    MapView(context).apply {
                                        setMultiTouchControls(true)
                                        controller.setZoom(15.0)
                                    }
                                },
                                modifier = Modifier.fillMaxSize(),
                                update = { mapView ->
                                    val point = GeoPoint(lat, lon)
                                    mapView.controller.setCenter(point)
                                    mapView.overlays.clear()
                                    val marker = Marker(mapView)
                                    marker.position = point
                                    marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                    mapView.overlays.add(marker)
                                    mapView.invalidate()
                                }
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = sectorCount,
                    onValueChange = { sectorCount = it },
                    label = { Text("Sectores") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }

            items(sectors) { sectorIndex ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = azimuths[sectorIndex] ?: "",
                        onValueChange = { azimuths[sectorIndex] = it },
                        label = { Text("Azimuth #$sectorIndex") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = pcis[sectorIndex] ?: "",
                        onValueChange = { pcis[sectorIndex] = it },
                        label = { Text("PCI #$sectorIndex") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }

            item {
                var isSaving by remember { mutableStateOf(false) }
                Button(
                    onClick = {
                        if (isSaving) return@Button
                        isSaving = true
                        val latVal = latitude.toDoubleOrNull() ?: 0.0
                        val lonVal = longitude.toDoubleOrNull() ?: 0.0
                        val sectorsData = sectors.map {
                            (azimuths[it]?.toFloatOrNull() ?: 0f) to (pcis[it]?.toIntOrNull() ?: 0)
                        }
                        viewModel.saveSite(cellId, latVal, lonVal, sectorsData)
                        onBack()
                    },
                    enabled = !isSaving && cellId.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                ) {
                    Text("Guardar y Volver")
                }
            }
        }
    }
}
