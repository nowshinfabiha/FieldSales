package com.corecraft.fieldsales.data

import androidx.room.withTransaction
import com.corecraft.fieldsales.OrderStatus
import com.corecraft.fieldsales.OutboxType
import com.corecraft.fieldsales.data.local.AppDatabase
import com.corecraft.fieldsales.data.local.entity.Order
import com.corecraft.fieldsales.data.local.entity.OrderLine
import com.corecraft.fieldsales.data.local.entity.OutboxOp
import com.corecraft.fieldsales.data.local.entity.Product
import java.util.UUID

class OrderRepository(private val db: AppDatabase) {

    /**
     * Turns the rep's selection into a final order.
     * Each line snapshots the product's name, price and price version as they are on THIS device
     * right now. That is the price the rep quoted to the shop, and it never changes afterwards,
     * even if the catalog is updated later.
     * Saved together with its outbox row in one transaction (see VisitRepository).
     */
    suspend fun submit(
        visitId: String,
        repId: String,
        shopId: String,
        items: List<Pair<Product, Int>>,
    ): String {
        val orderId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()

        val lines = items.map { (product, qty) ->
            OrderLine(
                orderId = orderId,
                productId = product.id,
                productName = product.name,
                qty = qty,
                unitPricePaisa = product.pricePaisa,
                priceVersion = product.priceVersion,
            )
        }
        val total = lines.sumOf { it.unitPricePaisa * it.qty }

        val order = Order(
            id = orderId,
            visitId = visitId,
            repId = repId,
            shopId = shopId,
            createdAt = now,
            status = OrderStatus.SUBMITTED,
            totalPaisa = total,
        )

        db.withTransaction {
            db.orderDao().saveWithLines(order, lines)
            db.outboxDao().enqueue(OutboxOp(type = OutboxType.ORDER, entityId = orderId, createdAt = now))
        }
        return orderId
    }
}
