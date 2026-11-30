package com.eduardomzm.android_firebase.utils

import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.storage.StorageReference
import com.google.firebase.storage.storage
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * Operaciones de Cloud Storage para las fotos.
 * Cada usuario sube sus fotos a su propia carpeta: photos/{uid}/{archivo}
 */
class CloudStorageManager(private val authManager: AuthManager) {
    private val storageRef = Firebase.storage.reference

    // Última lista descargada: al volver a la pestaña se muestra al instante mientras se actualiza
    private val _gallery = MutableStateFlow<List<String>>(emptyList())
    val gallery: StateFlow<List<String>> = _gallery.asStateFlow()

    private fun userPhotosRef(): StorageReference {
        val uid = authManager.getCurrentUser()?.uid ?: "sin_usuario"
        return storageRef.child("photos").child(uid)
    }

    suspend fun uploadFile(fileName: String, fileUri: Uri): AuthRes<Unit> {
        return try {
            userPhotosRef().child(fileName).putFile(fileUri).await()
            AuthRes.Success(Unit)
        } catch (e: Exception) {
            AuthRes.Error(e.message ?: "Error al subir la foto")
        }
    }

    /**
     * Descarga la lista de fotos del usuario, de la más reciente a la más antigua.
     * Los datos de cada foto se piden en paralelo, no una por una.
     */
    suspend fun refreshGallery(): AuthRes<Unit> {
        return try {
            val items = userPhotosRef().listAll().await().items
            val photos = coroutineScope {
                items.map { item ->
                    async {
                        val created = async { item.metadata.await().creationTimeMillis }
                        val url = async { item.downloadUrl.await().toString() }
                        created.await() to url.await()
                    }
                }.awaitAll()
            }
            _gallery.value = photos.sortedByDescending { it.first }.map { it.second }
            AuthRes.Success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error al cargar las fotos", e)
            AuthRes.Error(e.message ?: "Error al cargar las fotos")
        }
    }

    companion object {
        private const val TAG = "CloudStorage"
    }
}
