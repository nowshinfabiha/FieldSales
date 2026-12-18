package com.corecraft.fieldsales

import android.app.Application
import com.corecraft.fieldsales.data.local.AppDatabase
import com.corecraft.fieldsales.data.seed.SeedData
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
        appScope.launch { SeedData.seedIfEmpty(db) }
    }
}
