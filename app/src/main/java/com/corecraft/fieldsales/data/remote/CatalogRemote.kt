package com.corecraft.fieldsales.data.remote

import com.corecraft.fieldsales.Territory
import com.corecraft.fieldsales.data.local.entity.Product
import com.corecraft.fieldsales.data.local.entity.Shop
import com.corecraft.fieldsales.data.seed.SeedData
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await

/** Firestore collection names, in one place. */
object Collections {
    const val SHOPS = "shops"
    const val PRODUCTS = "products"
}

/**
 * Talks to Firestore for the read-only catalog (shops and products).
 * Documents are mapped by hand (not toObject) so the field names are visible and
 * a missing field gives a safe default instead of a crash.
 */
class CatalogRemote(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {

    // Source.SERVER = never answer from a cache: we want fresh data or a clear failure.
    suspend fun fetchShops(): List<Shop> =
        firestore.collection(Collections.SHOPS).get(Source.SERVER).await().documents.map { d ->
            Shop(
                id = d.id,
                name = d.getString("name") ?: "(unnamed shop)",
                address = d.getString("address") ?: "",
                lat = d.getDouble("lat") ?: 0.0,
                lng = d.getDouble("lng") ?: 0.0,
                repId = d.getString("repId") ?: Territory.SHARED,
            )
        }

    suspend fun fetchProducts(): List<Product> =
        firestore.collection(Collections.PRODUCTS).get(Source.SERVER).await().documents.map { d ->
            Product(
                id = d.id,
                name = d.getString("name") ?: "(unnamed product)",
                unit = d.getString("unit") ?: "pc",
                pricePaisa = d.getLong("pricePaisa") ?: 0L,
                priceVersion = (d.getLong("priceVersion") ?: 1L).toInt(),
                updatedAt = d.getLong("updatedAt") ?: 0L,
                active = d.getBoolean("active") ?: true,
            )
        }

    /**
     * DEV TOOL: writes the built-in sample catalog to Firestore, one atomic batch.
     * Safe to run twice (same document ids, so it overwrites rather than duplicates).
     */
    suspend fun uploadSampleCatalog() {
        val batch = firestore.batch()
        SeedData.shops.forEach { s ->
            batch.set(
                firestore.collection(Collections.SHOPS).document(s.id),
                mapOf(
                    "name" to s.name,
                    "address" to s.address,
                    "lat" to s.lat,
                    "lng" to s.lng,
                    "repId" to s.repId,
                ),
            )
        }
        SeedData.products.forEach { p ->
            batch.set(
                firestore.collection(Collections.PRODUCTS).document(p.id),
                mapOf(
                    "name" to p.name,
                    "unit" to p.unit,
                    "pricePaisa" to p.pricePaisa,
                    "priceVersion" to p.priceVersion,
                    "updatedAt" to p.updatedAt,
                    "active" to p.active,
                ),
            )
        }
        batch.commit().await()
    }
}
