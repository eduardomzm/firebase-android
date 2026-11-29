package com.eduardomzm.android_firebase.model

import com.google.firebase.firestore.Exclude

/**
 * Nota guardada como documento en la colección "notes" de Cloud Firestore.
 * El id es el id del documento, por eso no se guarda como campo.
 */
data class Note(
    @get:Exclude var id: String? = null,
    var userId: String = "",
    val title: String = "",
    val content: String = ""
)
