package com.corecraft.fieldsales.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.corecraft.fieldsales.Territory

@Entity(tableName = "shops")
data class Shop(
    @PrimaryKey val id: String,
    val name: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    val repId: String = Territory.SHARED,
)
