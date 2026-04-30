package com.lienzodigital.verificadorxfeeders.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lienzodigital.verificadorxfeeders.data.local.dao.SiteDao
import com.lienzodigital.verificadorxfeeders.data.local.entities.SectorEntity
import com.lienzodigital.verificadorxfeeders.data.local.entities.SiteEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SiteViewModel @Inject constructor(
    private val siteDao: SiteDao
) : ViewModel() {

    val sites = siteDao.getAllSites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveSite(name: String, lat: Double, lon: Double, sectors: List<Pair<Float, Int>>) {
        viewModelScope.launch {
            val site = SiteEntity(name = name, latitude = lat, longitude = lon)
            val sectorEntities = sectors.mapIndexed { index, pair ->
                SectorEntity(
                    siteId = 0, // Will be updated by transaction
                    sectorNumber = index + 1,
                    azimuth = pair.first,
                    pci = pair.second,
                    technology = "LTE" // Default
                )
            }
            siteDao.insertSiteWithSectors(site, sectorEntities)
        }
    }

    fun deleteSite(siteId: Long) {
        viewModelScope.launch {
            siteDao.deleteSite(siteId)
        }
    }

    suspend fun getFullSiteData(siteId: Long): Pair<SiteEntity, List<SectorEntity>>? {
        val site = sites.value.find { it.id == siteId } ?: return null
        val sectors = siteDao.getSectorsForSite(siteId)
        return site to sectors
    }
}
