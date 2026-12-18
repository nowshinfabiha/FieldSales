package com.corecraft.fieldsales

import android.app.Application
import com.corecraft.fieldsales.data.local.AppDatabase
import com.corecraft.fieldsales.data.seed.SeedData
import com.corecraft.fieldsales.data.sync.SyncScheduler
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Lives as long as the process. Holds the one shared database instance
 * (simple manual dependency injection: screens read it via `(application as FieldSalesApp).db`).
 */
class FieldSalesApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // lazy: opened on first use, then reused everywhere
    val db: AppDatabase by lazy { AppDatabase.build(this) }

    override fun onCreate() {
        super.onCreate()

        // Room is our offline store. Turn off Firestore's own disk cache so there is exactly
        // one source of truth (and one queue, our outbox) instead of two that could disagree.
        // This must run before the first Firestore call.
        FirebaseFirestore.getInstance().firestoreSettings = FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
            .build()

        // First launch with no catalog yet: fall back to the built-in sample data.
        appScope.launch { SeedData.seedIfEmpty(db) }

        // The ONE place that starts uploads: whenever the outbox GROWS (a check-in or order was
        // just saved), ask for a sync run. On app start the first value counts as growth, so
        // anything left over from an earlier session is picked up too.
        appScope.launch {
            var last = 0
            db.outboxDao().observeCount().collect { count ->
                if (count > last) SyncScheduler.request(this@FieldSalesApp)
                last = count
            }
        }
    }
}
