package com.corecraft.fieldsales.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class OrderWithLines(
    @Embedded val order: Order,
    @Relation(
        parentColumn = "id",
        entityColumn = "orderId",
    )
    val lines: List<OrderLine>,
)
