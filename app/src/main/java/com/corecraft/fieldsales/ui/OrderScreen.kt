package com.corecraft.fieldsales.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.corecraft.fieldsales.data.OrderRepository
import com.corecraft.fieldsales.data.local.AppDatabase
import com.corecraft.fieldsales.data.local.entity.Shop
import com.corecraft.fieldsales.formatBdt
import kotlinx.coroutines.launch

/**
 * Pick quantities from the product list and submit.
 * Quantities live in memory until Submit; only then is anything written (as a final order).
 * Prices come from the local catalog, so this works with no internet.
 */
@Composable
fun OrderScreen(db: AppDatabase, repId: String, shopId: String, visitId: String, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    val shop by produceState<Shop?>(null, shopId) { value = db.shopDao().getById(shopId) }
    val products by db.productDao().observeActive().collectAsStateWithLifecycle(emptyList())

    // productId -> quantity. HashMap (Serializable) so it survives rotation.
    var qty by rememberSaveable { mutableStateOf(HashMap<String, Int>()) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun setQty(productId: String, value: Int) {
        qty = HashMap(qty).apply { if (value <= 0) remove(productId) else put(productId, value) }
    }

    val itemCount = qty.values.sum()
    val total = products.sumOf { (qty[it.id] ?: 0) * it.pricePaisa }

    fun submit() {
        val items = products.filter { (qty[it.id] ?: 0) > 0 }.map { it to (qty[it.id] ?: 0) }
        if (items.isEmpty()) return
        saving = true
        error = null
        scope.launch {
            try {
                OrderRepository(db).submit(visitId, repId, shopId, items)
                onDone()
            } catch (e: Exception) {
                error = "Could not save the order: ${e.message}"
                saving = false
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title = "Order: ${shop?.name ?: ""}", onBack = onDone)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp),
        ) {
            items(products, key = { it.id }) { p ->
                val q = qty[p.id] ?: 0
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.titleSmall)
                        Text("${p.pricePaisa.formatBdt()} per ${p.unit}", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(onClick = { setQty(p.id, q - 1) }, enabled = q > 0) { Text("-") }
                        Text("$q", modifier = Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = { setQty(p.id, q + 1) }) { Text("+") }
                    }
                }
                HorizontalDivider()
            }
        }

        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Text("$itemCount units, total ${total.formatBdt()}", style = MaterialTheme.typography.titleMedium)
            Button(
                onClick = ::submit,
                enabled = itemCount > 0 && !saving,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) {
                Text(if (saving) "Saving..." else "Submit order")
            }
        }
    }
}
