package com.corecraft.fieldsales.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "outbox",
    indices = [
        Index(value = ["type", "entityId"], unique = true, name = "index_outbox_type_entityId")
    ]
)
data class OutboxItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val entityId: String,
    val attempts: Int = 0,
    val lastError: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)
