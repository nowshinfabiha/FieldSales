package com.corecraft.fieldsales.data.sync

import androidx.room.withTransaction
import com.corecraft.fieldsales.OutboxType
import com.corecraft.fieldsales.Rules
import com.corecraft.fieldsales.SyncStatus
import com.corecraft.fieldsales.data.local.AppDatabase
import com.corecraft.fieldsales.data.local.entity.OutboxOp
import com.corecraft.fieldsales.data.local.entity.Product
import com.corecraft.fieldsales.data.remote.CatalogRemote
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Empties the outbox: uploads each queued visit, photo and order, oldest first.
 *
 * Rules of the loop:
 *  - Oldest first, and STOP at the first failure. That keeps order (a visit always arrives
 *    before the order taken during it) and means a dropped connection just pauses the queue.
 *  - A network problem (offline, timeout) is "transient": nothing is counted against the item,
 *    we simply return false and WorkManager retries later with a growing delay.
 *  - A real error (e.g. permission denied) is counted. After Rules.MAX_SYNC_ATTEMPTS the item is
 *    parked and marked "Upload failed" so it no longer blocks the rest.
 *  - Only a confirmed success removes the outbox row. Until then the data is safe on the phone.
 *
 * Create one engine per run: it caches the server catalog for the duration of that run.
 */
class SyncEngine(
    private val db: AppDatabase,
    private val remote: SyncRemote = SyncRemote(),
    private val catalogRemote: CatalogRemote = CatalogRemote(),
) {

    private sealed interface Step {
        data object Done : Step                              // uploaded (or nothing left to do): remove from outbox
        data object Skip : Step                              // belongs to another account: leave it alone
        data class Permanent(val message: String) : Step     // server said no; count it
    }

    private var serverProducts: Map<String, Product>? = null

    /** Returns true when there is nothing more a retry could do; false asks WorkManager to retry later. */
    suspend fun run(uid: String): Boolean {
        val outbox = db.outboxDao()

        for (op in outbox.next(500)) {
            if (op.attempts >= Rules.MAX_SYNC_ATTEMPTS) continue // parked until the rep taps "Upload now"

            val step = try {
                process(op, uid)
            } catch (e: TimeoutCancellationException) {
                return false                                   // no usable connection: retry later
            } catch (e: CancellationException) {
                throw e                                        // work was cancelled: let it stop
            } catch (e: Exception) {
                if (isTransient(e)) return false
                Step.Permanent(e.message ?: e::class.java.simpleName)
            }

            when (step) {
                Step.Done -> outbox.remove(op.id)
                Step.Skip -> Unit
                is Step.Permanent -> {
                    outbox.recordFailure(op.id, step.message)
                    if (op.attempts + 1 >= Rules.MAX_SYNC_ATTEMPTS) markFailed(op)
                    return false
                }
            }
        }
        return true
    }

    private suspend fun process(op: OutboxOp, uid: String): Step = when (op.type) {
        OutboxType.VISIT -> uploadVisit(op, uid)
        OutboxType.PHOTO -> uploadPhoto(op, uid)
        OutboxType.ORDER -> uploadOrder(op, uid)
        else -> Step.Permanent("unknown outbox type ${op.type}")
    }

    private suspend fun uploadVisit(op: OutboxOp, uid: String): Step {
        val visit = db.visitDao().getById(op.entityId) ?: return Step.Done
        if (visit.repId != uid) return Step.Skip
        val shopName = db.shopDao().getById(visit.shopId)?.name ?: visit.shopId

        remote.uploadVisit(visit, shopName)
        db.visitDao(). setSyncStatus(visit.id, SyncStatus.SYNCED)
        return Step.Done
    }

    private suspend fun uploadPhoto(op: OutboxOp, uid: String): Step {
        val visit = db.visitDao().getById(op.entityId) ?: return Step.Done
        if (visit.repId != uid) return Step.Skip

        val file = visit.photoPath?.let { File(it) }
        if (file == null || !file.exists()) {
            // The file is gone (storage cleared). Retrying cannot bring it back.
            db.visitDao().setPhotoResult(visit.id, SyncStatus.FAILED, null)
            return Step.Done
        }
        val bytes = withContext(Dispatchers.IO) { file.readBytes() }
        if (bytes.size > Rules.MAX_PHOTO_BYTES) {
            return Step.Permanent("photo is ${bytes.size / 1024} KB, over the ${Rules.MAX_PHOTO_BYTES / 1024} KB limit")
        }

        remote.uploadPhoto(visit.id, visit.repId, bytes)
        db.visitDao().setPhotoResult(visit.id, SyncStatus.SYNCED, "${SyncCollections.PHOTOS}/${visit.id}")
        return Step.Done
    }

    private suspend fun uploadOrder(op: OutboxOp, uid: String): Step {
        val owl = db.orderDao().getWithLines(op.entityId) ?: return Step.Done
        if (owl.order.repId != uid) return Step.Skip
        val shopName = db.shopDao().getById(owl.order.shopId)?.name ?: owl.order.shopId

        // CONFLICT CHECK: compare what the rep quoted with the server's catalog as of right now.
        val catalog = currentCatalog()
        val reviews = owl.lines.map { PriceCheck.review(it, catalog[it.productId]) }

        remote.uploadOrder(owl.order, shopName, reviews)

        // Remember on the phone what we found, so the rep can see it too.
        val needsReview = reviews.any { it.needsReview }
        db.withTransaction {
            reviews.filter { it.needsReview && it.serverPricePaisa != null }.forEach {
                db.orderDao().updateLine(it.line.copy(serverPricePaisa = it.serverPricePaisa))
            }
            db.orderDao().setSyncResult(owl.order.id, SyncStatus.SYNCED, needsReview)
        }
        return Step.Done
    }

    /**
     * The server's current product list, downloaded at most once per run, and also saved into the
     * phone's catalog so the NEXT order is priced correctly.
     * If the download fails, the exception propagates and the order simply waits for the next retry:
     * we never upload an order we could not check.
     */
    private suspend fun currentCatalog(): Map<String, Product> {
        serverProducts?.let { return it }
        val list = withTimeout(Rules.FIREBASE_TIMEOUT_MS) { catalogRemote.fetchProducts() }
        db.productDao().upsertAll(list)
        return list.associateBy { it.id }.also { serverProducts = it }
    }

    private suspend fun markFailed(op: OutboxOp) {
        when (op.type) {
            OutboxType.VISIT -> db.visitDao().setSyncStatus(op.entityId, SyncStatus.FAILED)
            OutboxType.PHOTO -> db.visitDao().setPhotoResult(op.entityId, SyncStatus.FAILED, null)
            OutboxType.ORDER -> db.orderDao().setSyncStatus(op.entityId, SyncStatus.FAILED)
        }
    }

    /** Errors that mean "try again later" (connection trouble), as opposed to "the server refused this". */
    private fun isTransient(e: Exception): Boolean = when (e) {
        is IOException -> true
        is FirebaseFirestoreException -> e.code in TRANSIENT_CODES
        else -> false
    }

    private companion object {
        val TRANSIENT_CODES = setOf(
            Code.UNAVAILABLE, Code.DEADLINE_EXCEEDED, Code.ABORTED, Code.RESOURCE_EXHAUSTED,
            Code.CANCELLED, Code.UNAUTHENTICATED, Code.INTERNAL, Code.UNKNOWN,
        )
    }
}
