package com.eduardomzm.android_firebase.utils

import com.eduardomzm.android_firebase.model.Note
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Operaciones de Cloud Firestore para las notas.
 * Todas las notas viven en la colección "notes" y cada documento guarda el userId de su dueño.
 */
class FirestoreManager(private val authManager: AuthManager) {
    private val notes = Firebase.firestore.collection("notes")

    private val userId: String
        get() = authManager.getCurrentUser()?.uid ?: ""

    suspend fun addNote(note: Note) {
        notes.add(note.copy(userId = userId)).await()
    }

    suspend fun updateNote(note: Note) {
        val id = note.id ?: return
        notes.document(id).set(note.copy(userId = userId)).await()
    }

    suspend fun deleteNote(noteId: String) {
        notes.document(noteId).delete().await()
    }

    /** Emite las notas del usuario, ordenadas por título, cada vez que cambian. */
    fun getNotesFlow(): Flow<List<Note>> = callbackFlow {
        // Se ordena en el teléfono: whereEqualTo + orderBy en otro campo requeriría un índice compuesto
        val subscription = notes.whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents.orEmpty().mapNotNull { document ->
                    document.toObject(Note::class.java)?.apply { id = document.id }
                }
                trySend(list.sortedBy { it.title.lowercase() })
            }
        awaitClose { subscription.remove() }
    }
}
