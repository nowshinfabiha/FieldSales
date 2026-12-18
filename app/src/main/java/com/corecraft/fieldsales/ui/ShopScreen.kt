package com.corecraft.fieldsales.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.corecraft.fieldsales.data.local.AppDatabase
import com.corecraft.fieldsales.data.local.entity.Shop
import com.corecraft.fieldsales.formatBdt
import com.corecraft.fieldsales.formatTime
import com.corecraft.fieldsales.startOfTodayMillis
import kotlin.math.roundToInt

/** One shop: today's visits and orders there, plus the two actions (check in, take order). */
@Composable
fun ShopScreen(
    db: AppDatabase,
    repId: String,
    shopId: String,
    onBack: () -> Unit,
    onCheckIn: () -> Unit,
    onOrder: (visitId: String) -> Unit,
) {
    val shop by produceState<Shop?>(null, shopId) { value = db.shopDao().getById(shopId) }
    val since = remember { startOfTodayMillis() }

    val allVisits by db.visitDao().observeSince(repId, since).collectAsStateWithLifecycle(emptyList())
    val allOrders by db.orderDao().observeSince(repId, since).collectAsStateWithLifecycle(emptyList())
    val visits = allVisits.filter { it.shopId == shopId }          // newest first
    val orders = allOrders.filter { it.order.shopId == shopId }
    val latestVisit = visits.firstOrNull()

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title = shop?.name ?: "Shop", onBack = onBack)

        LazyColumn(contentPadding = PaddingValues(16.dp)) {
            item {
                shop?.let { Text(it.address, style = MaterialTheme.typography.bodyMedium) }
                Spacer(Modifier.height(12.dp))
                Button(onClick = onCheckIn, modifier = Modifier.fillMaxWidth()) {
                    Text(if (latestVisit == null) "Check in" else "Check in again")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { latestVisit?.let { onOrder(it.id) } },
                    enabled = latestVisit != null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    // Orders belong to a visit: no proof of visit, no order.
                    Text(if (latestVisit == null) "Check in first to take an order" else "Take order")
                }
                Spacer(Modifier.height(16.dp))
                Text("Today's visits", style = MaterialTheme.typography.titleMedium)
                if (visits.isEmpty()) Text("None yet.", style = MaterialTheme.typography.bodySmall)
            }
            items(visits, key = { it.id }) { v ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            "${v.capturedAt.formatTime()}, ${v.distanceM.roundToInt()} m from shop",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        if (v.outsideRange) {
                            Text(
                                "Outside range. Reason: ${v.farReason ?: "-"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        if (v.isMockLocation) {
                            Text(
                                "Mock location detected",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Text("Visit: ${syncLabel(v.syncStatus)}", style = MaterialTheme.typography.labelMedium)
                        Text("Photo: ${syncLabel(v.photoSyncStatus)}", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            item {
                Spacer(Modifier.height(16.dp))
                Text("Today's orders", style = MaterialTheme.typography.titleMedium)
                if (orders.isEmpty()) Text("None yet.", style = MaterialTheme.typography.bodySmall)
            }
            items(orders, key = { it.order.id }) { o ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            "${o.order.createdAt.formatTime()}, ${o.lines.size} items, ${o.order.totalPaisa.formatBdt()}",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        if (o.order.hasPriceChange) {
                            // Set by the sync check: the server's catalog no longer matches what was quoted.
                            Text(
                                "Some prices or products changed while you were offline. Your quoted prices are kept; your manager will review.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Text(syncLabel(o.order.syncStatus), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
