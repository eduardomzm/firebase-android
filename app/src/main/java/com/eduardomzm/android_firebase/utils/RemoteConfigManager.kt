package com.eduardomzm.android_firebase.utils

import android.util.Log
import com.eduardomzm.android_firebase.R
import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.ConfigUpdate
import com.google.firebase.remoteconfig.ConfigUpdateListener
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lee los parámetros de Firebase Remote Config y los expone como estados que la UI observa.
 * Cuando cambias un valor en la consola y lo publicas, la app lo recibe en tiempo real.
 */
class RemoteConfigManager {
    private val remoteConfig = Firebase.remoteConfig

    private val _welcomeMessage = MutableStateFlow("Bienvenidx")
    val welcomeMessage: StateFlow<String> = _welcomeMessage.asStateFlow()

    private val _isButtonVisible = MutableStateFlow(true)
    val isButtonVisible: StateFlow<Boolean> = _isButtonVisible.asStateFlow()

    init {
        remoteConfig.setConfigSettingsAsync(
            remoteConfigSettings { minimumFetchIntervalInSeconds = 3600 }
        )
        remoteConfig.setDefaultsAsync(R.xml.remote_config_defaults)

        // Actualizaciones en tiempo real: llegan en cuanto publicas cambios en la consola
        remoteConfig.addOnConfigUpdateListener(object : ConfigUpdateListener {
            override fun onUpdate(configUpdate: ConfigUpdate) {
                Log.d(TAG, "Parámetros actualizados: ${configUpdate.updatedKeys}")
                if (configUpdate.updatedKeys.any { it == WELCOME_MESSAGE_KEY || it == IS_BUTTON_VISIBLE_KEY }) {
                    remoteConfig.activate().addOnCompleteListener { publishValues() }
                }
            }

            override fun onError(error: FirebaseRemoteConfigException) {
                Log.w(TAG, "Error en la actualización en tiempo real", error)
            }
        })

        // Valores guardados de la última vez y luego la descarga inicial
        publishValues()
        remoteConfig.fetchAndActivate().addOnCompleteListener { task ->
            Log.d(TAG, if (task.isSuccessful) "Fetch correcto, actualizado=${task.result}" else "Fetch falló")
            publishValues()
        }
    }

    private fun publishValues() {
        _welcomeMessage.value = remoteConfig.getString(WELCOME_MESSAGE_KEY)
        _isButtonVisible.value = remoteConfig.getBoolean(IS_BUTTON_VISIBLE_KEY)
    }

    companion object {
        private const val TAG = "RemoteConfig"
        const val WELCOME_MESSAGE_KEY = "welcome_message"
        const val IS_BUTTON_VISIBLE_KEY = "is_button_visible"
    }
}
