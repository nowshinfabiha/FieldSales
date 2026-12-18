package com.corecraft.fieldsales.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.corecraft.fieldsales.FieldSalesApp
import com.google.firebase.auth.FirebaseAuth
import java.util.concurrent.TimeUnit

/**
 * Runs the sync engine in the background. WorkManager guarantees it runs even if the app is
 * closed, and only starts when the phone has a network connection.
 */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // Signed out: leave the outbox alone; it is sent after the next sign-in.
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return Result.success()
        val db = (applicationContext as FieldSalesApp).db

        return if (SyncEngine(db).run(uid)) Result.success() else Result.retry()
    }
}

object SyncScheduler {
    private const val WORK_NAME = "sync-outbox"

    /**
     * Asks for a sync run. Safe to call as often as you like.
     *  - CONNECTED: waits for a network by itself, so it also fires when signal comes back.
     *  - APPEND_OR_REPLACE: if a run is already in progress, queue another AFTER it, so an item
     *    added mid-run is never missed (KEEP would silently drop the new request).
     *  - EXPONENTIAL backoff: a failing run is retried after 30 s, 1 min, 2 min, ...
     */
    fun request(context: Context) {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }
}
