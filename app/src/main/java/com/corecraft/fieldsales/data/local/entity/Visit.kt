package com.corecraft.fieldsales.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.corecraft.fieldsales.SyncStatus

@Entity(
    tableName = "visits",
    foreignKeys = [
        ForeignKey(
            entity = Shop::class,
            parentColumns = ["id"],
            childColumns = ["shopId"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.NO_ACTION,
        )
    ],
    indices = [
        Index(value = ["shopId"], name = "index_visits_shopId"),
        Index(value = ["capturedAt"], name = "index_visits_capturedAt"),
    ]
)
data class Visit(
    @PrimaryKey val id: String,
    val repId: String,
    val shopId: String,
    val lat: Double,
    val lng: Double,
    val accuracyM: Float,
    val distanceM: Float,
    val outsideRange: Boolean,
    val farReason: String? = null,
    val isMockLocation: Boolean,
    val photoPath: String? = null,
    val photoUrl: String? = null,
    val capturedAt: Long,
    val syncStatus: String = SyncStatus.PENDING,
    val photoSyncStatus: String = SyncStatus.PENDING,
)
