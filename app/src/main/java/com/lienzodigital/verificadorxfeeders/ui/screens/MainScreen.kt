package com.lienzodigital.verificadorxfeeders.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun MainScreen(
    onNavigateToSiteData: () -> Unit,
    onNavigateToMeasure: () -> Unit,
    onNavigateToSavedResults: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Button(
            onClick = onNavigateToSiteData,
            modifier = Modifier.fillMaxWidth(0.8f).padding(8.dp)
        ) {
            Text("Ingresar datos del sitio")
        }
        Button(
            onClick = onNavigateToMeasure,
            modifier = Modifier.fillMaxWidth(0.8f).padding(8.dp)
        ) {
            Text("Medir")
        }
        Button(
            onClick = onNavigateToSavedResults,
            modifier = Modifier.fillMaxWidth(0.8f).padding(8.dp)
        ) {
            Text("Resultados guardados")
        }
    }
}
