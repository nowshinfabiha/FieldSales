package com.corecraft.fieldsales.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.Build
import com.corecraft.fieldsales.Rules
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/** Gets one fresh GPS fix. Never returns an old cached location: a stale fix is not proof of presence. */
class LocationHelper(context: Context) {
    private val client = LocationServices.getFusedLocationProviderClient(context.applicationContext)

    /** Returns null if no fix arrives within [Rules.GPS_TIMEOUT_MS]. The caller checks permission first. */
    @SuppressLint("MissingPermission")
    suspend fun currentFix(): Location? {
        val cancel = CancellationTokenSource()
        return try {
            withTimeoutOrNull(Rules.GPS_TIMEOUT_MS) {
                client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancel.token).await()
            }
        } catch (_: SecurityException) {
            null
        } finally {
            cancel.cancel() // stop the GPS request if we timed out
        }
    }
}

/** True if Android says this location came from a fake-GPS app. */
@Suppress("DEPRECATION")
fun Location.isMocked(): Boolean =
    if (Build.VERSION.SDK_INT >= 31) isMock else isFromMockProvider

/** Straight-line distance in metres between a fix and a shop. */
fun distanceMeters(fix: Location, shopLat: Double, shopLng: Double): Float {
    val out = FloatArray(1)
    Location.distanceBetween(fix.latitude, fix.longitude, shopLat, shopLng, out)
    return out[0]
}
