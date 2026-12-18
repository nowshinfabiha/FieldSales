package com.corecraft.fieldsales.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A retail outlet. Downloaded from the server; the rep never edits it. */
@Entity(tableName = "shops")
data class Shop(
    @PrimaryKey val id: String,
    val name: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    /** Which rep this shop is assigned to. */
    val repId: String,
)
