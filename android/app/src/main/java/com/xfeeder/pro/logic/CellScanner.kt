package com.xfeeder.pro.logic

import android.annotation.SuppressLint
import android.content.Context
import android.telephony.*
import android.util.Log
import com.xfeeder.pro.models.CellData
import kotlin.math.*

class CellScanner(private val context: Context) {

    private val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager

    @SuppressLint("MissingPermission")
    fun captureCurrentCellInfo(): CellData? {
        val allCellInfo = telephonyManager.allCellInfo ?: return null
        
        // Buscamos la celda servidora (isRegistered == true)
        val servingCell = allCellInfo.find { it.isRegistered } ?: return null
        
        return when (servingCell) {
            is CellInfoLte -> {
                val id = servingCell.cellIdentity
                val ss = servingCell.cellSignalStrength
                CellData(
                    pci = id.pci,
                    arfcn = id.earfcn,
                    tac = id.tac,
                    mcc = id.mccString ?: "",
                    mnc = id.mncString ?: "",
                    rsrp = ss.rsrp,
                    band = getLteBand(id.earfcn),
                    type = "LTE"
                )
            }
            is CellInfoNr -> {
                val id = servingCell.cellIdentity as CellIdentityNr
                val ss = servingCell.cellSignalStrength as CellSignalStrengthNr
                CellData(
                    pci = id.pci,
                    arfcn = id.nrarfcn,
                    tac = id.tac,
                    mcc = id.mccString ?: "",
                    mnc = id.mncString ?: "",
                    rsrp = ss.ssRsrp,
                    band = getNrBand(id.nrarfcn),
                    type = "NR"
                )
            }
            else -> null
        }
    }

    private fun getLteBand(earfcn: Int): Int {
        // Lógica simplificada de mapeo EARFCN a Banda
        return when {
            earfcn in 0..599 -> 1
            earfcn in 600..1199 -> 2
            earfcn in 1200..1949 -> 3
            earfcn in 1950..2399 -> 4
            earfcn in 2400..2649 -> 5
            earfcn in 2750..3449 -> 7
            earfcn in 9210..9659 -> 28
            else -> 0
        }
    }

    private fun getNrBand(nrarfcn: Int): Int {
        // Lógica para 5G NR
        return 0 // Implementar según tablas 3GPP
    }
}

data class CellData(
    val pci: Int,
    val arfcn: Int,
    val tac: Int,
    val mcc: String,
    val mnc: String,
    val rsrp: Int,
    val band: Int,
    val type: String
)

// --- Lógica de Verificación ---
object CrossfeederValidator {
    
    fun calculateBearing(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLon = Math.toRadians(lon2 - lon1)
        val y = sin(dLon) * cos(Math.toRadians(lat2))
        val x = cos(Math.toRadians(lat1)) * sin(Math.toRadians(lat2)) -
                sin(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * cos(dLon)
        return (Math.toDegrees(atan2(y, x)) + 360) % 360
    }

    fun validatePoints(
        points: List<MeasurementPoint>,
        siteLat: Double,
        siteLng: Double,
        azimuths: List<Int>,
        sectorPCIs: List<Int>
    ): Boolean {
        if (points.isEmpty()) return false
        
        var validCount = 0
        val beamwidth = 65.0
        val halfBeam = beamwidth / 2.0

        for (point in points) {
            val bearing = calculateBearing(siteLat, siteLng, point.lat, point.lng)
            
            // Encontrar a qué sector pertenece este punto
            val targetSectorIndex = azimuths.indexOfFirst { az ->
                var diff = abs(bearing - az)
                if (diff > 180) diff = 360 - diff
                diff <= halfBeam
            }

            if (targetSectorIndex != -1) {
                if (point.detectedPCI == sectorPCIs[targetSectorIndex]) {
                    validCount++
                }
            }
        }

        val passRate = validCount.toDouble() / points.size
        return passRate >= 0.85
    }
}

data class MeasurementPoint(
    val lat: Double,
    val lng: Double,
    val detectedPCI: Int
)
