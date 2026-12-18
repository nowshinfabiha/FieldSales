package com.corecraft.fieldsales.data.sync

import com.corecraft.fieldsales.Rules
import com.corecraft.fieldsales.data.local.entity.Order
import com.corecraft.fieldsales.data.local.entity.Visit
import com.corecraft.fieldsales.dayKey
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

object SyncCollections {
    const val VISITS = "visits"
    const val ORDERS = "orders"
    const val PHOTOS = "visit_photos"
}

/**
 * Writes visits, photos and orders to Firestore.
 *
 * Every document id is the UUID created on the phone, and every write is set() (not add()).
 * So if an upload is repeated (retry after a timeout, or a worker that ran twice), it overwrites
 * the same document and can never create a duplicate. That is what makes retries safe.
 *
 * Each document carries two time fields so the manager page can judge the phone's clock:
 *   syncDeviceTime = the phone's clock when it uploaded
 *   syncedAt       = the SERVER's clock at the same moment (FieldValue.serverTimestamp)
 * If they differ by more than Rules.MAX_CLOCK_SKEW_MS the phone's timestamps can't be trusted.
 */
class SyncRemote(private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()) {

    private suspend fun <T> timed(block: suspend () -> T): T =
        withTimeout(Rules.FIREBASE_TIMEOUT_MS) { block() }

    private fun email(): String? = FirebaseAuth.getInstance().currentUser?.email

    suspend fun uploadVisit(v: Visit, shopName: String) = timed {
        firestore.collection(SyncCollections.VISITS).document(v.id).set(
            mapOf<String, Any?>(
                "repId" to v.repId,
                "repEmail" to email(),
                "shopId" to v.shopId,
                "shopName" to shopName,
                "lat" to v.lat,
                "lng" to v.lng,
                "accuracyM" to v.accuracyM.toDouble(),
                "distanceM" to v.distanceM.toDouble(),
                "outsideRange" to v.outsideRange,
                "farReason" to v.farReason,
                "isMockLocation" to v.isMockLocation,
                "capturedAt" to v.capturedAt,
                "dayKey" to v.capturedAt.dayKey(),
                "photoRef" to "${SyncCollections.PHOTOS}/${v.id}",
                "syncDeviceTime" to System.currentTimeMillis(),
                "syncedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
    }

    /** The photo travels as a blob in its own document, so the visit row stays small and fast to list. */
    suspend fun uploadPhoto(visitId: String, repId: String, bytes: ByteArray) = timed {
        firestore.collection(SyncCollections.PHOTOS).document(visitId).set(
            mapOf<String, Any?>(
                "repId" to repId,
                "contentType" to "image/jpeg",
                "sizeBytes" to bytes.size.toLong(),
                "data" to Blob.fromBytes(bytes),
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
    }

    suspend fun uploadOrder(order: Order, shopName: String, reviews: List<LineReview>) = timed {
        val quotedTotal = order.totalPaisa
        // What the order would cost at today's server prices; equals quotedTotal when nothing changed.
        val currentTotal = reviews.sumOf { it.line.qty * (it.serverPricePaisa ?: it.line.unitPricePaisa) }

        firestore.collection(SyncCollections.ORDERS).document(order.id).set(
            mapOf<String, Any?>(
                "visitId" to order.visitId,
                "repId" to order.repId,
                "repEmail" to email(),
                "shopId" to order.shopId,
                "shopName" to shopName,
                "createdAt" to order.createdAt,
                "dayKey" to order.createdAt.dayKey(),
                // The price the rep quoted: this is the total that is honored.
                "totalPaisa" to quotedTotal,
                "totalAtCurrentPricesPaisa" to currentTotal,
                "needsReview" to reviews.any { it.needsReview },
                "lines" to reviews.map { r ->
                    mapOf<String, Any?>(
                        "productId" to r.line.productId,
                        "productName" to r.line.productName,
                        "qty" to r.line.qty.toLong(),
                        "unitPricePaisa" to r.line.unitPricePaisa,
                        "priceVersion" to r.line.priceVersion.toLong(),
                        "status" to r.status,
                        "serverPricePaisa" to r.serverPricePaisa,
                    )
                },
                "syncDeviceTime" to System.currentTimeMillis(),
                "syncedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
    }
}
