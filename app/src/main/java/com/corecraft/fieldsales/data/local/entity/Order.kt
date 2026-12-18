package com.corecraft.fieldsales.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.corecraft.fieldsales.OrderStatus
import com.corecraft.fieldsales.SyncStatus

@Entity(
    tableName = "orders",
    foreignKeys = [
        ForeignKey(
            entity = Visit::class,
            parentColumns = ["id"],
            childColumns = ["visitId"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.NO_ACTION,
        )
    ],
    indices = [
        Index(value = ["visitId"], name = "index_orders_visitId"),
    ]
)
data class Order(
    @PrimaryKey val id: String,
    val visitId: String,
    val repId: String,
    val shopId: String,
    val createdAt: Long,
    val status: String = OrderStatus.DRAFT,
    val totalPaisa: Long,
    val hasPriceChange: Boolean = false,
    val syncStatus: String = SyncStatus.PENDING,
)
