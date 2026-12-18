package com.corecraft.fieldsales.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.corecraft.fieldsales.OrderStatus
import com.corecraft.fieldsales.SyncStatus

/** An order taken during a visit. A DRAFT can be edited; a SUBMITTED order is final. */
@Entity(
    tableName = "orders",
    foreignKeys = [
        ForeignKey(
            entity = Visit::class,
            parentColumns = ["id"],
            childColumns = ["visitId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("visitId")],
)
data class Order(
    @PrimaryKey val id: String,
    val visitId: String,
    val repId: String,
    val shopId: String,
    val createdAt: Long,
    val status: String = OrderStatus.DRAFT,
    val totalPaisa: Long = 0,
    /** Set at sync time when a line's price no longer matches the server catalog. */
    val hasPriceChange: Boolean = false,
    val syncStatus: String = SyncStatus.PENDING,
)

/**
 * One product line. [unitPricePaisa] and [priceVersion] are a snapshot of what the rep
 * actually quoted, so later catalog changes can never rewrite history.
 */
@Entity(
    tableName = "order_lines",
    foreignKeys = [
        ForeignKey(
            entity = Order::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("orderId")],
)
data class OrderLine(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: String,
    val productId: String,
    /** Name copied at order time so the line stays readable if the product is later removed. */
    val productName: String,
    val qty: Int,
    val unitPricePaisa: Long,
    val priceVersion: Int,
    /** Filled in at sync time when the server price differs; null otherwise. */
    val serverPricePaisa: Long? = null,
)

/** An order together with its lines, loaded in one query. */
data class OrderWithLines(
    @Embedded val order: Order,
    @Relation(parentColumn = "id", entityColumn = "orderId")
    val lines: List<OrderLine>,
)
