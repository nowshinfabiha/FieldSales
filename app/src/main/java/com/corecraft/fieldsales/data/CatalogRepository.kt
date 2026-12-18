package com.corecraft.fieldsales.data

import androidx.room.withTransaction
import com.corecraft.fieldsales.Rules
import com.corecraft.fieldsales.data.local.AppDatabase
import com.corecraft.fieldsales.data.remote.CatalogRemote
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.cancellation.CancellationException

/** Outcome of a catalog download. The UI never sees exceptions, only one of these. */
sealed interface CatalogResult {
    data class Updated(val shops: Int, val products: Int) : CatalogResult
    data class Failed(val reason: String) : CatalogResult
}

/**
 * Pulls shops and products from Firestore into Room.
 * If anything goes wrong (no network, timeout, permission) the local data is left untouched
 * and the rep keeps working from the last good copy. That is the whole offline story for reads.
 */
class CatalogRepository(
    private val db: AppDatabase,
    private val remote: CatalogRemote = CatalogRemote(),
) {

    suspend fun refresh(): CatalogResult = try {
        withTimeout(Rules.CATALOG_TIMEOUT_MS) {
            // Download everything first, write only if BOTH downloads succeeded.
            val shops = remote.fetchShops()
            val products = remote.fetchProducts()

            // One transaction: readers never see new shops with old products.
            db.withTransaction {
                db.shopDao().upsertAll(shops)
                db.productDao().upsertAll(products)
            }
            CatalogResult.Updated(shops.size, products.size)
        }
    } catch (_: TimeoutCancellationException) {
        // Must be caught before CancellationException (it is a subclass of it).
        CatalogResult.Failed("no connection")
    } catch (e: CancellationException) {
        throw e // the screen was closed; let cancellation propagate normally
    } catch (e: Exception) {
        CatalogResult.Failed(e.message ?: "unknown error")
    }
}
