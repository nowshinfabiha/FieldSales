package com.corecraft.fieldsales

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.corecraft.fieldsales.data.local.AppDatabase
import com.corecraft.fieldsales.ui.HomeScreen
import com.corecraft.fieldsales.ui.LoginScreen
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = (application as FieldSalesApp).db
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppRoot(db)
                }
            }
        }
    }
}

/**
 * Chooses the screen from the sign-in state: no user = login, user = home.
 * Because it listens to Firebase Auth, signing in or out anywhere switches screens automatically.
 */
@Composable
private fun AppRoot(db: AppDatabase) {
    val auth = remember { FirebaseAuth.getInstance() }
    // currentUser is read from local storage, so this works with no internet after the first login.
    var uid by remember { mutableStateOf(auth.currentUser?.uid) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { uid = it.currentUser?.uid }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val signedInUid = uid
    if (signedInUid == null) {
        LoginScreen()
    } else {
        HomeScreen(db = db, repId = signedInUid)
    }
}
