package com.corecraft.fieldsales.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.corecraft.fieldsales.Rules
import com.corecraft.fieldsales.data.VisitRepository
import com.corecraft.fieldsales.data.local.AppDatabase
import com.corecraft.fieldsales.data.local.entity.Shop
import com.corecraft.fieldsales.data.local.entity.Visit
import com.corecraft.fieldsales.util.LocationHelper
import com.corecraft.fieldsales.util.PhotoUtils
import com.corecraft.fieldsales.util.distanceMeters
import com.corecraft.fieldsales.util.isMocked
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

private sealed interface LocState {
    data object Idle : LocState
    data object Locating : LocState
    data class Got(val fix: Location) : LocState
    data class Failed(val message: String) : LocState
}

/**
 * Check-in = proof of visit: a fresh GPS fix + a photo taken right now.
 *
 * Far from the shop is ALLOWED but flagged, and the rep must type a reason (see README "Decisions").
 * The check-in button stays disabled until there is a location, a photo, and (if far) a reason.
 */
@Composable
fun CheckInScreen(db: AppDatabase, repId: String, shopId: String, onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val shop by produceState<Shop?>(null, shopId) { value = db.shopDao().getById(shopId) }

    // Created once per screen visit and kept across rotation. The photo file is named after it.
    val visitId = rememberSaveable { UUID.randomUUID().toString() }
    var photoTaken by rememberSaveable { mutableStateOf(false) }
    var reason by rememberSaveable { mutableStateOf("") }
    var photoVersion by remember { mutableIntStateOf(0) }
    var locState by remember { mutableStateOf<LocState>(LocState.Idle) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    // ---- Location ----
    val locationHelper = remember { LocationHelper(context) }

    fun fetchLocation() {
        locState = LocState.Locating
        scope.launch {
            val fix = locationHelper.currentFix()
            locState = if (fix != null) LocState.Got(fix)
            else LocState.Failed("No GPS fix. Move to an open area and try again.")
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants.values.any { it }) fetchLocation()
        else locState = LocState.Failed("Location permission is needed to prove the visit. Allow it and try again.")
    }

    fun requestLocation() {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED) {
            fetchLocation()
        } else {
            permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }

    LaunchedEffect(Unit) { requestLocation() }

    // ---- Photo ----
    val photoFile = remember(visitId) {
        File(File(context.filesDir, "visit_photos").apply { mkdirs() }, "$visitId.jpg")
    }
    val photoUri = remember(photoFile) {
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
    }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        if (saved) {
            scope.launch {
                PhotoUtils.shrinkInPlace(photoFile)
                photoTaken = true
                photoVersion++
            }
        }
    }
    val thumbnail by produceState<ImageBitmap?>(null, photoVersion, photoTaken) {
        value = if (photoTaken) {
            withContext(Dispatchers.IO) {
                BitmapFactory.decodeFile(photoFile.path, BitmapFactory.Options().apply { inSampleSize = 2 })?.asImageBitmap()
            }
        } else null
    }

    // ---- Derived values for the UI ----
    val fix = (locState as? LocState.Got)?.fix
    val distance = if (fix != null && shop != null) distanceMeters(fix, shop!!.lat, shop!!.lng) else null
    // Allowed distance is the radius OR the GPS error, whichever is larger: a fix with 300 m
    // of uncertainty can't honestly be called "outside" a 100 m radius.
    val outside = if (fix != null && distance != null) distance > maxOf(Rules.CHECKIN_RADIUS_M, fix.accuracy) else false
    val reasonOk = !outside || reason.isNotBlank()
    val canCheckIn = fix != null && photoTaken && reasonOk && !saving

    fun cancel() {
        photoFile.delete() // don't leave an orphan photo behind
        onDone()
    }

    fun checkIn() {
        val f = fix ?: return
        val d = distance ?: return
        saving = true
        error = null
        scope.launch {
            try {
                VisitRepository(db).checkIn(
                    Visit(
                        id = visitId,
                        repId = repId,
                        shopId = shopId,
                        lat = f.latitude,
                        lng = f.longitude,
                        accuracyM = f.accuracy,
                        distanceM = d,
                        outsideRange = outside,
                        farReason = if (outside) reason.trim() else null,
                        isMockLocation = f.isMocked(),
                        photoPath = photoFile.absolutePath,
                        capturedAt = System.currentTimeMillis(),
                    ),
                )
                onDone()
            } catch (e: Exception) {
                error = "Could not save the check-in: ${e.message}"
                saving = false
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title = "Check in: ${shop?.name ?: ""}", onBack = ::cancel)

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        ) {
            // 1. Location
            Text("1. Your location", style = MaterialTheme.typography.titleMedium)
            Card(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Column(Modifier.padding(12.dp)) {
                    when (val s = locState) {
                        LocState.Idle, LocState.Locating -> Text("Getting GPS fix...")
                        is LocState.Failed -> {
                            Text(s.message, color = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = ::requestLocation) { Text("Try again") }
                        }
                        is LocState.Got -> {
                            Text("${distance?.roundToInt()} m from the shop", style = MaterialTheme.typography.titleSmall)
                            Text("GPS accuracy about ${s.fix.accuracy.roundToInt()} m", style = MaterialTheme.typography.bodySmall)
                            if (outside) {
                                Text(
                                    "Outside the ${Rules.CHECKIN_RADIUS_M.roundToInt()} m range. You can still check in, but it will be flagged for your manager.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            } else {
                                Text("Within range", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = ::requestLocation) { Text("Refresh location") }
                        }
                    }
                }
            }

            if (outside) {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Why are you checking in from here? (required)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
            }

            // 2. Photo
            Spacer(Modifier.height(8.dp))
            Text("2. Photo of the shop", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            thumbnail?.let {
                Image(
                    bitmap = it,
                    contentDescription = "Photo of the shop",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                )
                Spacer(Modifier.height(8.dp))
            }
            OutlinedButton(onClick = { takePicture.launch(photoUri) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (photoTaken) "Retake photo" else "Take photo")
            }

            // 3. Confirm
            Spacer(Modifier.height(24.dp))
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = ::checkIn, enabled = canCheckIn, modifier = Modifier.fillMaxWidth()) {
                Text(if (saving) "Saving..." else "Check in")
            }
            if (!canCheckIn && !saving) {
                Text(
                    when {
                        fix == null -> "Waiting for location."
                        !photoTaken -> "Take a photo to continue."
                        else -> "Enter a reason to continue."
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
