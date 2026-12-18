package com.corecraft.fieldsales.ui

import android.content.pm.ApplicationInfo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.corecraft.fieldsales.data.CatalogRepository
import com.corecraft.fieldsales.data.CatalogResult
import com.corecraft.fieldsales.data.local.AppDatabase
import com.corecraft.fieldsales.data.remote.CatalogRemote
import com.corecraft.fieldsales.data.sync.SyncScheduler
import com.corecraft.fieldsales.startOfTodayMillis
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

/** The rep's shop list, with today's progress. Tapping a shop opens it. */
@Composable
fun HomeScreen(db: AppDatabase, repId: String, onOpenShop: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { CatalogRepository(db) }
    val since = remember { startOfTodayMillis() }

    val shops by db.shopDao().observeForRep(repId).collectAsStateWithLifecycle(emptyList())
    val visits by db.visitDao().observeSince(repId, since).collectAsStateWithLifecycle(emptyList())
    val orders by db.orderDao().observeSince(repId, since).collectAsStateWithLifecycle(emptyList())
    val waiting by db.outboxDao().observeCount().collectAsStateWithLifecycle(0)
    val visitedShopIds = remember(visits) { visits.map { it.shopId }.toSet() }

    var status by remember { mutableStateOf("Not synced yet") }
    var busy by remember { mutableStateOf(false) }

    val isDebugBuild = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    val email = FirebaseAuth.getInstance().currentUser?.email ?: "unknown"

    fun syncCatalog() {
        if (busy) return
        busy = true
        scope.launch {
            status = when (val r = repository.refresh()) {
                is CatalogResult.Updated -> "Catalog updated: ${r.shops} shops, ${r.products} products"
                is CatalogResult.Failed -> "Offline: showing saved data (${r.reason})"
            }
            busy = false
        }
    }

    fun uploadNow() {
        scope.launch {
            db.outboxDao().resetAttempts() // give parked (failed) uploads a fresh start
            SyncScheduler.request(context)
            status = "Upload requested. It runs as soon as there is a connection."
        }
    }

    fun uploadSample() {
        if (busy) return
        busy = true
        status = "Uploading sample catalog..."
        scope.launch {
            status = try {
                withTimeout(15_000) { CatalogRemote().uploadSampleCatalog() }
                "Sample catalog uploaded. Tap Refresh catalog."
            } catch (e: Exception) {
                "Upload failed: ${if (e.message?.contains("PERMISSION_DENIED") == true) "only a manager account can change the catalog" else e.message ?: "no connection"}"            }
            busy = false
        }
    }

    // On opening the app: refresh the catalog, and flush anything left in the outbox
    // (e.g. after signing in again, or if the phone was off when signal returned).
    LaunchedEffect(Unit) {
        SyncScheduler.request(context)
        syncCatalog()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
    ) {
        item {
            Text("Signed in as $email", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "Today: ${visits.size} visits, ${orders.size} orders",
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                if (waiting == 0) "Everything is uploaded" else "$waiting items waiting to upload",
                style = MaterialTheme.typography.bodyMedium,
                color = if (waiting == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
            Text(status, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = ::uploadNow) { Text("Upload now") }
                OutlinedButton(onClick = ::syncCatalog, enabled = !busy) { Text("Refresh catalog") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { FirebaseAuth.getInstance().signOut() }) { Text("Sign out") }
            }
            if (isDebugBuild) {
                Spacer(Modifier.height(4.dp))
                OutlinedButton(onClick = ::uploadSample, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text("DEV: upload sample catalog to Firestore")
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Your shops", style = MaterialTheme.typography.titleMedium)
        }
        items(shops, key = { it.id }) { shop ->
            Card(
                onClick = { onOpenShop(shop.id) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(shop.name, style = MaterialTheme.typography.titleSmall)
                    Text(shop.address, style = MaterialTheme.typography.bodySmall)
                    if (shop.id in visitedShopIds) {
                        Text("Visited today", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
