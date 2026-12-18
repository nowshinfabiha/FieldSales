package com.corecraft.fieldsales.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A sellable item. [priceVersion] goes up every time the price changes on the server.
 * Orders remember the version they were priced at, which is how we detect
 * "price changed while the rep was offline" at sync time.
 */
@Entity(tableName = "products")
data class Product(
    @PrimaryKey val id: String,
    val name: String,
    val unit: String,
    val pricePaisa: Long,
    val priceVersion: Int,
    /** Server time of the last change, epoch millis. */
    val updatedAt: Long,
    /** false = discontinued. Kept (not deleted) so old orders still resolve. */
    val active: Boolean = true,
)
