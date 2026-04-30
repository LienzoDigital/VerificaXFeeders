package com.lienzodigital.verificadorxfeeders.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sites")
data class SiteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val status: String = "PENDING", // PASS, FAIL, PENDING
    val timestamp: Long = System.currentTimeMillis()
)
