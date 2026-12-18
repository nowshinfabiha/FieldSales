package com.corecraft.fieldsales

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.corecraft.fieldsales.data.local.AppDatabase

/**
 * Milestone 1 screen: proves the local database works by showing what is in it.
 * Real screens (login, check-in, order) replace this in later milestones.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = (application as FieldSalesApp).db
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    DatabaseCheckScreen(db)
                }
            }
        }
    }
}

@Composable
private fun DatabaseCheckScreen(db: AppDatabase) {
    // collectAsStateWithLifecycle turns a Room Flow into UI state that updates itself
    val shops by db.shopDao().observeForRep(DevIdentity.REP_ID).collectAsStateWithLifecycle(emptyList())
    val products by db.productDao().observeActive().collectAsStateWithLifecycle(emptyList())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
    ) {
        item {
            Text("Field Sales: local database", style = MaterialTheme.typography.headlineSmall)
            Text(
                "${shops.size} shops, ${products.size} sellable products (works with no internet)",
                style = MaterialTheme.typography.bodyMedium,
            )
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
