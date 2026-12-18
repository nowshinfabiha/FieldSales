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
import com.corecraft.fieldsales.formatBdt
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

/**
 * Temporary home screen for milestone 2: shows who is signed in, whether the catalog
 * downloaded, and what is in the local database. Check-in and orders replace the lists later.
 */
@Composable
fun HomeScreen(db: AppDatabase, repId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { CatalogRepository(db) }

    val shops by db.shopDao().observeForRep(repId).collectAsStateWithLifecycle(emptyList())
    val products by db.productDao().observeActive().collectAsStateWithLifecycle(emptyList())

    var status by remember { mutableStateOf("Not synced yet") }
    var busy by remember { mutableStateOf(false) }

    // The upload button is a developer convenience: it only exists in debug builds.
    val isDebugBuild = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    val email = FirebaseAuth.getInstance().currentUser?.email ?: "unknown"

    fun syncNow() {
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

    fun uploadSample() {
        if (busy) return
        busy = true
        status = "Uploading sample catalog..."
        scope.launch {
            status = try {
                withTimeout(15_000) { CatalogRemote().uploadSampleCatalog() }
                "Sample catalog uploaded. Tap Sync now."
            } catch (e: Exception) {
                "Upload failed: ${e.message ?: "no connection"}"
            }
            busy = false
        }
    }

    // Download the catalog once when the screen opens.
    LaunchedEffect(Unit) { syncNow() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
    ) {
        item {
            Text("Signed in as $email", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(4.dp))
            Text(status, style = MaterialTheme.typography.titleSmall)
            Text(
                "${shops.size} shops, ${products.size} sellable products on this device",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = ::syncNow, enabled = !busy) { Text("Sync now") }
                OutlinedButton(onClick = { FirebaseAuth.getInstance().signOut() }) { Text("Sign out") }
            }
            if (isDebugBuild) {
                Spacer(Modifier.height(4.dp))
                OutlinedButton(onClick = ::uploadSample, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text("DEV: upload sample catalog to Firestore")
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Shops", style = MaterialTheme.typography.titleMedium)
        }
        items(shops, key = { it.id }) { shop ->
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(shop.name, style = MaterialTheme.typography.titleSmall)
                    Text(shop.address, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Spacer(Modifier.height(16.dp))
            Text("Products", style = MaterialTheme.typography.titleMedium)
        }
        items(products, key = { it.id }) { p ->
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text("${p.name} (per ${p.unit})", style = MaterialTheme.typography.titleSmall)
                    Text(p.pricePaisa.formatBdt(), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
