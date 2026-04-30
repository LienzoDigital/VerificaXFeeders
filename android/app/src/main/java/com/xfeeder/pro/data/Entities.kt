package com.xfeeder.pro.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters

@Entity(tableName = "sites")
data class SiteEntity(
    @PrimaryKey val cellId: String,
    val latitude: Double,
    val longitude: Double,
    val sectors: Int = 3,
    val azimuths: List<Int>,
    val pcis: List<Int>
)

@Entity(tableName = "measurements")
data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val siteCellId: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isPass: Boolean,
    val dataJson: String // Guardaremos los puntos del recorrido como JSON para simplicidad
)
