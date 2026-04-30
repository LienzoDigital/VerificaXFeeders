package com.lienzodigital.verificadorxfeeders.ui.screens

import android.content.Context
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.lienzodigital.verificadorxfeeders.ui.viewmodels.MeasureViewModel
import com.lienzodigital.verificadorxfeeders.ui.viewmodels.SiteViewModel
import com.lienzodigital.verificadorxfeeders.utils.PciColorUtils
import kotlinx.coroutines.delay
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import kotlin.math.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasureScreen(
    onBack: () -> Unit,
    viewModel: MeasureViewModel = hiltViewModel(),
    siteViewModel: SiteViewModel = hiltViewModel()
) {
    val isMeasuring by viewModel.isMeasuring.collectAsState()
    val measurements by viewModel.measurements.collectAsState()
    val sites by siteViewModel.sites.collectAsState(initial = emptyList())
    val currentSite by viewModel.selectedSite.collectAsState()
    val sectors by viewModel.sectors.collectAsState()

    var showSiteSelection by remember { mutableStateOf(currentSite == null) }
    var showStatus by remember { mutableStateOf<Pair<String, Color>?>(null) }

    if (showSiteSelection) {
        AlertDialog(
            onDismissRequest = { if (currentSite != null) showSiteSelection = false },
            title = { Text("Seleccionar Sitio") },
            text = {
                Box(modifier = Modifier.heightIn(max = 300.dp)) {
                    LazyColumn {
                        items(sites) { site ->
                            ListItem(
                                headlineContent = { Text(site.name) },
                                modifier = Modifier.clickable {
                                    viewModel.selectSite(site)
                                    showSiteSelection = false
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (currentSite != null) {
                    TextButton(onClick = { showSiteSelection = false }) {
                        Text("Cancelar")
                    }
                }
            }
        )
    }

    LaunchedEffect(showStatus) {
        if (showStatus != null) {
            delay(3000)
            showStatus = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Medir: ${currentSite?.name ?: "Seleccione sitio"}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { showSiteSelection = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Cambiar sitio")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Button(onClick = { viewModel.startMeasuring() }, enabled = !isMeasuring && currentSite != null) {
                    Text("Iniciar")
                }
                Button(onClick = { 
                    viewModel.stopMeasuring()
                    if (currentSite != null) {
                        val isPass = viewModel.evaluateCrossfeeder()
                        showStatus = if (isPass) "PASS" to Color.Green else "ERROR" to Color.Red
                    }
                }, enabled = isMeasuring) {
                    Text("Finalizar")
                }
            }

            showStatus?.let { (text, color) ->
                Text(
                    text = text,
                    color = color,
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            Card(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                    AndroidView(
                        factory = { context ->
                            MapView(context).apply {
                                setMultiTouchControls(true)
                                controller.setZoom(17.0)
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        update = { mapView ->
                            mapView.overlays.clear()
                            
                            currentSite?.let { site ->
                                val sitePoint = GeoPoint(site.latitude, site.longitude)
                                
                                // Dibujar sectores
                                sectors.forEach { sector ->
                                    val baseColor = PciColorUtils.getColorForPci(sector.pci)
                                    val color = baseColor.copy(alpha = 0.25f)
                                    val sectorOverlay = createSectorOverlay(sitePoint, sector.azimuth, 65f, 150.0, color)
                                    // Usar un color de borde más visible para distinguir sectores
                                    sectorOverlay.outlinePaint.color = baseColor.copy(alpha = 0.6f).toArgb()
                                    sectorOverlay.outlinePaint.strokeWidth = 3f
                                    mapView.overlays.add(sectorOverlay)
                                }

                                val marker = Marker(mapView)
                                marker.position = sitePoint
                                marker.title = site.name
                                mapView.overlays.add(marker)
                                
                                if (measurements.isEmpty()) {
                                    mapView.controller.setCenter(sitePoint)
                                }
                            }

                            // Dibujar recorrido
                            measurements.forEach { point ->
                                val dot = Marker(mapView)
                                dot.position = GeoPoint(point.latitude, point.longitude)
                                dot.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                dot.icon = createCircleDrawable(mapView.context, PciColorUtils.getArgbForPci(point.pci))
                                mapView.overlays.add(dot)
                            }
                            
                            if (measurements.isNotEmpty()) {
                                val last = measurements.last()
                                mapView.controller.animateTo(GeoPoint(last.latitude, last.longitude))
                            }
                            
                            mapView.invalidate()
                        }
                    )
                }
            }

            Button(
                onClick = { viewModel.reset() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 16.dp)
            ) {
                Text("Reiniciar medición")
            }
        }
    }
}

private fun createSectorOverlay(center: GeoPoint, azimuth: Float, beamWidth: Float, radius: Double, color: Color): Polygon {
    val polygon = Polygon()
    val points = mutableListOf<GeoPoint>()
    points.add(center)
    
    val startAngle = azimuth - beamWidth / 2
    val endAngle = azimuth + beamWidth / 2
    
    val steps = 20
    for (i in 0..steps) {
        val angle = startAngle + (endAngle - startAngle) * i / steps
        points.add(calculateDestinationPoint(center, radius, angle.toDouble()))
    }
    points.add(center)
    
    polygon.points = points
    polygon.fillPaint.color = color.toArgb()
    polygon.outlinePaint.color = color.copy(alpha = 0.8f).toArgb()
    polygon.outlinePaint.strokeWidth = 2f
    return polygon
}

private fun calculateDestinationPoint(start: GeoPoint, radius: Double, bearing: Double): GeoPoint {
    val earthRadius = 6371000.0 // meters
    val dist = radius / earthRadius
    val brng = Math.toRadians(bearing)
    val lat1 = Math.toRadians(start.latitude)
    val lon1 = Math.toRadians(start.longitude)

    val lat2 = asin(sin(lat1) * cos(dist) + cos(lat1) * sin(dist) * cos(brng))
    val lon2 = lon1 + atan2(sin(brng) * sin(dist) * cos(lat1), cos(dist) - sin(lat1) * sin(lat2))

    return GeoPoint(Math.toDegrees(lat2), Math.toDegrees(lon2))
}

private fun createCircleDrawable(context: Context, color: Int): android.graphics.drawable.Drawable {
    val size = 20
    val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val paint = Paint()
    paint.color = color
    paint.style = Paint.Style.FILL
    canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
    return BitmapDrawable(context.resources, bitmap)
}
