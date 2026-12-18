package com.corecraft.fieldsales.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.corecraft.fieldsales.SyncStatus

/**
 * One check-in at a shop = proof of visit.
 *
 * The id is a UUID made on the device. Because the server document uses the same id,
 * retrying a failed upload overwrites the same document instead of creating a duplicate.
 */
@Entity(
    tableName = "visits",
    foreignKeys = [
        ForeignKey(
            entity = Shop::class,
            parentColumns = ["id"],
            childColumns = ["shopId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("shopId"), Index("capturedAt")],
)
data class Visit(
    @PrimaryKey val id: String,
    val repId: String,
    val shopId: String,

    // Where the phone said it was
    val lat: Double,
    val lng: Double,
    val accuracyM: Float,
    /** Straight-line distance from the shop's saved location, metres. */
    val distanceM: Float,

    // Integrity flags the manager can see
    val outsideRange: Boolean,
    /** Required note from the rep when [outsideRange] is true. */
    val farReason: String? = null,
    /** Android reported the location as mocked (fake GPS app). */
    val isMockLocation: Boolean = false,

    // Photo proof: local file first, cloud URL after upload
    val photoPath: String? = null,
    val photoUrl: String? = null,

    /** Device clock, epoch millis. Compared with the server clock at sync time. */
    val capturedAt: Long,
    val syncStatus: String = SyncStatus.PENDING,
    val photoSyncStatus: String = SyncStatus.PENDING,
)
