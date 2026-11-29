package com.eduardomzm.android_firebase.utils

import android.net.Uri
import com.google.firebase.Firebase
import com.google.firebase.storage.StorageReference
import com.google.firebase.storage.storage
import kotlinx.coroutines.tasks.await

/**
 * Operaciones de Cloud Storage para las fotos.
 * Cada usuario sube sus fotos a su propia carpeta: photos/{uid}/{archivo}
 */
class CloudStorageManager(private val authManager: AuthManager) {
    private val storageRef = Firebase.storage.reference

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

    /** Devuelve las URLs de descarga de todas las fotos del usuario, de la más nueva a la más vieja. */
    suspend fun getUserImages(): List<String> {
        return try {
            val items = userPhotosRef().listAll().await().items.sortedByDescending { it.name }
            items.map { it.downloadUrl.await().toString() }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
