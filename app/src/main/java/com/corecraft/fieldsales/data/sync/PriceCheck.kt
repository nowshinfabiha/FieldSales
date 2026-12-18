package com.corecraft.fieldsales.data.sync

import com.corecraft.fieldsales.data.local.entity.OrderLine
import com.corecraft.fieldsales.data.local.entity.Product

/** What we found when comparing one order line with the server's current catalog. */
data class LineReview(
    val line: OrderLine,
    /** One of the [PriceCheck] status constants. */
    val status: String,
    /** The server's current price for the product, when it still exists. */
    val serverPricePaisa: Long?,
) {
    val needsReview: Boolean get() = status != PriceCheck.OK
}

/**
 * THE CONFLICT RULE for "the price changed while the rep was offline".
 *
 * Policy: the price the rep quoted to the shop is HONORED, because the shop agreed to buy at
 * that price. Nothing is silently rewritten. Instead the line is flagged and the manager sees
 * both prices and the difference, and decides (accept, or renegotiate with the shop).
 *
 * This is a pure function (no database, no network) so it is easy to read and to test.
 */
object PriceCheck {
    const val OK = "ok"
    const val PRICE_CHANGED = "price_changed"
    const val DISCONTINUED = "discontinued"
    const val UNAVAILABLE = "unavailable"   // product no longer exists on the server at all

    fun review(line: OrderLine, server: Product?): LineReview = when {
        server == null -> LineReview(line, UNAVAILABLE, null)
        !server.active -> LineReview(line, DISCONTINUED, server.pricePaisa)
        // Compare the actual price, not just the version number: a version bump with the
        // same price is not a conflict worth interrupting a manager for.
        server.pricePaisa != line.unitPricePaisa -> LineReview(line, PRICE_CHANGED, server.pricePaisa)
        else -> LineReview(line, OK, server.pricePaisa)
    }
}
