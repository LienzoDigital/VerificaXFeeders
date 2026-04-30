package com.lienzodigital.verificadorxfeeders.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.lienzodigital.verificadorxfeeders.data.local.dao.SiteDao
import com.lienzodigital.verificadorxfeeders.data.local.entities.SectorEntity
import com.lienzodigital.verificadorxfeeders.data.local.entities.SiteEntity

@Database(
    entities = [SiteEntity::class, SectorEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun siteDao(): SiteDao
}
