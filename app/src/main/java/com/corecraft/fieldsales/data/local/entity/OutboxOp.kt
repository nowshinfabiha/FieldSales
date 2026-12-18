package com.corecraft.fieldsales.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * The outbox: a durable to-do list of things that still have to reach the server.
 * Saving a visit/order and adding its outbox row happen in ONE database transaction,
 * so a crash can never leave data that is saved but will never be uploaded.
 *
 * Rows are processed oldest-first (autoincrement id), which keeps
 * VISIT -> PHOTO -> ORDER in the right order.
 */
@Entity(
    tableName = "outbox",
    indices = [Index(value = ["type", "entityId"], unique = true)],
)
data class OutboxOp(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** One of [com.corecraft.fieldsales.OutboxType]. */
    val type: String,
    /** The id of the visit or order this operation is about. */
    val entityId: String,
    val attempts: Int = 0,
    val lastError: String? = null,
    val createdAt: Long,
)
