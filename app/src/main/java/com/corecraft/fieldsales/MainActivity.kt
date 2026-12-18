package com.corecraft.fieldsales

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.corecraft.fieldsales.data.local.AppDatabase
import com.corecraft.fieldsales.theme.FieldSalesTheme
import com.corecraft.fieldsales.ui.CheckInScreen
import com.corecraft.fieldsales.ui.HomeScreen
import com.corecraft.fieldsales.ui.LoginScreen
import com.corecraft.fieldsales.ui.OrderScreen
import com.corecraft.fieldsales.ui.Route
import com.corecraft.fieldsales.ui.ShopScreen
import com.corecraft.fieldsales.ui.parent
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = (application as FieldSalesApp).db
//        setContent {
//            MaterialTheme {
//                // Android 15+ draws apps edge-to-edge. safeDrawingPadding keeps content out from
//                // under the status bar, camera cutout, navigation bar and keyboard.
//                Surface(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
//                    AppRoot(db)
//                }
//            }
//            FieldSalesTheme {
//                FieldSalesApp()
//            }
//        }

            setContent {
                FieldSalesTheme {
                    Surface(
                        modifier = Modifier.fillMaxSize().safeDrawingPadding()
                    ) {
                        AppRoot(db)
                    }
                }
            }

    }
}

/**
 * Chooses the screen from (a) the sign-in state and (b) the current route.
 * No user = login. Signing out anywhere resets to the shop list for the next user.
 */
@Composable
private fun AppRoot(db: AppDatabase) {
    val auth = remember { FirebaseAuth.getInstance() }
    // currentUser is read from local storage, so this works with no internet after the first login.
    var uid by remember { mutableStateOf(auth.currentUser?.uid) }
    var route by rememberSaveable { mutableStateOf<Route>(Route.Home) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener {
            uid = it.currentUser?.uid
            if (it.currentUser == null) route = Route.Home
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    // The system Back button walks up one level (Order/CheckIn -> Shop -> Home).
    BackHandler(enabled = route != Route.Home) { route = route.parent() }

    val repId = uid
    if (repId == null) {
        LoginScreen()
        return
    }

    when (val r = route) {
        Route.Home -> HomeScreen(
            db = db,
            repId = repId,
            onOpenShop = { route = Route.Shop(it) },
        )
        is Route.Shop -> ShopScreen(
            db = db,
            repId = repId,
            shopId = r.shopId,
            onBack = { route = Route.Home },
            onCheckIn = { route = Route.CheckIn(r.shopId) },
            onOrder = { visitId -> route = Route.Order(r.shopId, visitId) },
        )
        is Route.CheckIn -> CheckInScreen(
            db = db,
            repId = repId,
            shopId = r.shopId,
            onDone = { route = Route.Shop(r.shopId) },
        )
        is Route.Order -> OrderScreen(
            db = db,
            repId = repId,
            shopId = r.shopId,
            visitId = r.visitId,
            onDone = { route = Route.Shop(r.shopId) },
        )
    }
}
