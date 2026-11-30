package com.eduardomzm.android_firebase

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.eduardomzm.android_firebase.ui.navigation.Navigation
import com.eduardomzm.android_firebase.ui.theme.AndroidFirebaseTheme
import com.google.firebase.messaging.FirebaseMessaging

class MainActivity : ComponentActivity() {

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        Log.d(MyFirebaseService.TAG, "Permiso de notificaciones: $isGranted")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        askNotificationPermission()
        logFcmToken()

        setContent {
            AndroidFirebaseTheme {
                Navigation(this)
            }
        }
    }

    /** En Android 13 o superior hay que pedir permiso para mostrar notificaciones. */
    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    /** Imprime en Logcat el token del dispositivo para enviarle mensajes de prueba desde la consola. */
    private fun logFcmToken() {
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                Log.d(MyFirebaseService.TAG, "Token FCM: ${task.result}")
            } else {
                Log.w(MyFirebaseService.TAG, "No se pudo obtener el token FCM", task.exception)
            }
        }
    }
}
