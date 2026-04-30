package com.lienzodigital.verificadorxfeeders.utils

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

object PciColorUtils {
    private val colors = listOf(
        Color(0xFFFF0000), // Red
        Color(0xFF00FF00), // Green
        Color(0xFF0000FF), // Blue
        Color(0xFFFFFF00), // Yellow
        Color(0xFFFF00FF), // Magenta
        Color(0xFF00FFFF), // Cyan
        Color(0xFFFFA500), // Orange
        Color(0xFF800080), // Purple
        Color(0xFF008080), // Teal
        Color(0xFFA52A2A), // Brown
        Color(0xFF808000), // Olive
        Color(0xFF000080)  // Navy
    )

    fun getColorForPci(pci: Int): Color {
        if (pci < 0) return Color.Gray
        return colors[pci % colors.size]
    }

    fun getArgbForPci(pci: Int): Int {
        return getColorForPci(pci).toArgb()
    }
}
