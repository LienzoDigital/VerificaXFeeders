package com.lienzodigital.verificadorxfeeders.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.lienzodigital.verificadorxfeeders.data.local.entities.SectorEntity
import com.lienzodigital.verificadorxfeeders.data.local.entities.SiteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SiteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSite(site: SiteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSectors(sectors: List<SectorEntity>)

    @Transaction
    suspend fun insertSiteWithSectors(site: SiteEntity, sectors: List<SectorEntity>) {
        val siteId = insertSite(site)
        val sectorsWithId = sectors.map { it.copy(siteId = siteId) }
        insertSectors(sectorsWithId)
    }

    @Query("SELECT * FROM sites ORDER BY timestamp DESC")
    fun getAllSites(): Flow<List<SiteEntity>>

    @Query("SELECT * FROM sectors WHERE siteId = :siteId")
    suspend fun getSectorsForSite(siteId: Long): List<SectorEntity>

    @Query("DELETE FROM sites WHERE id = :siteId")
    suspend fun deleteSite(siteId: Long)

    @Query("UPDATE sites SET status = :status WHERE id = :siteId")
    suspend fun updateSiteStatus(siteId: Long, status: String)
}
