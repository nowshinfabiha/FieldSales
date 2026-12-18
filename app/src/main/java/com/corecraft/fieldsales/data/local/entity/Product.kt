package com.corecraft.fieldsales.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class Product(
    @PrimaryKey val id: String,
    val name: String,
    val unit: String,
    val pricePaisa: Long,
    val priceVersion: Int = 1,
    val updatedAt: Long = 0L,
    val active: Boolean = true,
)
