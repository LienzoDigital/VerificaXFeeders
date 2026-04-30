package com.lienzodigital.verificadorxfeeders.ui.viewmodels

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.telephony.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.*
import com.lienzodigital.verificadorxfeeders.data.local.dao.SiteDao
import com.lienzodigital.verificadorxfeeders.data.local.entities.SectorEntity
import com.lienzodigital.verificadorxfeeders.data.local.entities.SiteEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.*

data class MeasurementPoint(
    val latitude: Double,
    val longitude: Double,
    val pci: Int,
    val rsrp: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@HiltViewModel
class MeasureViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val siteDao: SiteDao
) : ViewModel() {

    private val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
    
    private val _measurements = MutableStateFlow<List<MeasurementPoint>>(emptyList())
    val measurements = _measurements.asStateFlow()

    private val _isMeasuring = MutableStateFlow(false)
    val isMeasuring = _isMeasuring.asStateFlow()

    private val _selectedSite = MutableStateFlow<SiteEntity?>(null)
    val selectedSite = _selectedSite.asStateFlow()

    private val _sectors = MutableStateFlow<List<SectorEntity>>(emptyList())
    val sectors = _sectors.asStateFlow()

    fun selectSite(site: SiteEntity) {
        _selectedSite.value = site
        viewModelScope.launch {
            _sectors.value = siteDao.getSectorsForSite(site.id)
        }
    }

    @SuppressLint("MissingPermission")
    fun startMeasuring() {
        if (_selectedSite.value == null) return
        _isMeasuring.value = true
        
        viewModelScope.launch {
            while (_isMeasuring.value) {
                fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
                    location?.let { loc ->
                        val cellInfoList = telephonyManager.allCellInfo
                        cellInfoList?.firstOrNull { it.isRegistered }?.let { info ->
                            val pci = when (info) {
                                is CellInfoLte -> info.cellIdentity.pci
                                is CellInfoNr -> (info.cellIdentity as CellIdentityNr).pci
                                else -> -1
                            }
                            val rsrp = when (info) {
                                is CellInfoLte -> info.cellSignalStrength.rsrp
                                is CellInfoNr -> (info.cellSignalStrength as CellSignalStrengthNr).dbm
                                else -> -140
                            }
                            
                            if (pci != -1) {
                                _measurements.value += MeasurementPoint(loc.latitude, loc.longitude, pci, rsrp)
                            }
                        }
                    }
                }
                delay(2000)
            }
        }
    }

    fun stopMeasuring() {
        _isMeasuring.value = false
    }

    fun reset() {
        _measurements.value = emptyList()
    }

    fun evaluateCrossfeeder(): Boolean {
        val site = _selectedSite.value ?: return false
        val targetSectors = _sectors.value
        if (_measurements.value.isEmpty() || targetSectors.isEmpty()) return false
        
        var matches = 0
        _measurements.value.forEach { point ->
            val angle = calculateBearing(site.latitude, site.longitude, point.latitude, point.longitude)
            val matchedSector = targetSectors.find { sector ->
                isWithinBeam(angle, sector.azimuth, 65f) && sector.pci == point.pci
            }
            if (matchedSector != null) matches++
        }
        
        val isPass = (matches.toFloat() / _measurements.value.size) >= 0.85f
        
        viewModelScope.launch {
            siteDao.updateSiteStatus(site.id, if (isPass) "PASS" else "FAIL")
        }
        
        return isPass
    }

    private fun calculateBearing(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val deltaLambda = Math.toRadians(lon2 - lon1)
        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        return ((Math.toDegrees(atan2(y, x)) + 360) % 360).toFloat()
    }

    private fun isWithinBeam(angle: Float, azimuth: Float, beamWidth: Float): Boolean {
        val diff = abs(angle - azimuth)
        val wrappedDiff = if (diff > 180) 360 - diff else diff
        return wrappedDiff <= beamWidth / 2
    }
}
