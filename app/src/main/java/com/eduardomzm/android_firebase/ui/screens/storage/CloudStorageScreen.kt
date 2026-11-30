package com.eduardomzm.android_firebase.ui.screens.storage

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.eduardomzm.android_firebase.utils.AuthRes
import com.eduardomzm.android_firebase.utils.CloudStorageManager
import com.eduardomzm.android_firebase.utils.Photo
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pestaña de fotos (Cloud Storage).
 * - Toque: abre la foto en pantalla completa, con opción de borrarla.
 * - Pulsación larga: entra al modo selección para borrar varias fotos a la vez.
 */
@Composable
fun CloudStorageScreen(storage: CloudStorageManager) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val gallery by storage.gallery.collectAsState()
    var loading by remember { mutableStateOf(gallery.isEmpty()) }
    var busy by remember { mutableStateOf(false) }          // subiendo o borrando
    var pendingPhoto by remember { mutableStateOf<File?>(null) } // archivo temporal de la cámara

    var selected by remember { mutableStateOf(setOf<String>()) } // rutas seleccionadas
    var viewing by remember { mutableStateOf<Photo?>(null) }     // foto abierta en pantalla completa
    var toDelete by remember { mutableStateOf<List<Photo>>(emptyList()) } // pendientes de confirmar

    val selecting = selected.isNotEmpty()

    // El botón "atrás" primero cancela la selección
    BackHandler(enabled = selecting) { selected = emptySet() }

    suspend fun refreshGallery() {
        val result = storage.refreshGallery()
        if (result is AuthRes.Error) {
            Toast.makeText(context, "No se pudieron cargar las fotos", Toast.LENGTH_SHORT).show()
        }
        loading = false
    }

    fun upload(fileName: String, uri: Uri) {
        scope.launch {
            busy = true
            when (val result = storage.uploadFile(fileName, uri)) {
                is AuthRes.Success -> {
                    Toast.makeText(context, "Foto subida", Toast.LENGTH_SHORT).show()
                    refreshGallery()
                }
                is AuthRes.Error -> Toast.makeText(context, result.errorMessage, Toast.LENGTH_LONG).show()
            }
            busy = false
        }
    }

    fun delete(photos: List<Photo>) {
        scope.launch {
            busy = true
            when (val result = storage.deletePhotos(photos)) {
                is AuthRes.Success -> {
                    val msg = if (photos.size == 1) "Foto eliminada" else "${photos.size} fotos eliminadas"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
                is AuthRes.Error -> Toast.makeText(context, result.errorMessage, Toast.LENGTH_LONG).show()
            }
            selected = emptySet()
            viewing = null
            busy = false
        }
    }

    // Al entrar a la pestaña se muestran las fotos guardadas y se actualizan en segundo plano
    LaunchedEffect(Unit) { refreshGallery() }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val file = pendingPhoto
        if (success && file != null) {
            upload(file.name, context.uriFor(file))
        } else {
            Toast.makeText(context, "No se tomó la foto", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchCamera() {
        val file = context.createImageFile()
        pendingPhoto = file
        cameraLauncher.launch(context.uriFor(file))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera()
        else Toast.makeText(context, "Se necesita permiso de cámara", Toast.LENGTH_SHORT).show()
    }

    // Selector de fotos del sistema (no necesita permisos)
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) upload("${timeStamp()}_galeria.jpg", uri)
    }

    Scaffold(
        topBar = {
            if (selecting) {
                SelectionBar(
                    count = selected.size,
                    allSelected = selected.size == gallery.size,
                    onCancel = { selected = emptySet() },
                    onSelectAll = {
                        selected = if (selected.size == gallery.size) emptySet()
                        else gallery.map { it.path }.toSet()
                    },
                    onDelete = { toDelete = gallery.filter { it.path in selected } }
                )
            }
        },
        floatingActionButton = {
            if (!selecting) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SmallFloatingActionButton(
                        onClick = {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(imageVector = Icons.Default.PhotoLibrary, contentDescription = "Elegir de la galería")
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    FloatingActionButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) launchCamera() else permissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    ) {
                        Icon(imageVector = Icons.Default.CameraAlt, contentDescription = "Tomar foto")
                    }
                }
            }
        }
    ) { contentPadding ->
        Box(
            modifier = Modifier
                .padding(contentPadding)
                .fillMaxSize()
        ) {
            when {
                gallery.isEmpty() && loading ->
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))

                gallery.isEmpty() -> EmptyGallery()

                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(gallery, key = { it.path }) { photo ->
                        PhotoItem(
                            photo = photo,
                            isSelected = photo.path in selected,
                            selecting = selecting,
                            onClick = {
                                if (selecting) selected = selected.toggle(photo.path)
                                else viewing = photo
                            },
                            onLongClick = { selected = selected.toggle(photo.path) }
                        )
                    }
                }
            }
            if (busy && !(gallery.isEmpty() && loading)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }

    viewing?.let { photo ->
        PhotoViewer(
            photo = photo,
            onClose = { viewing = null },
            onDelete = { toDelete = listOf(photo) }
        )
    }

    if (toDelete.isNotEmpty()) {
        val count = toDelete.size
        AlertDialog(
            onDismissRequest = { toDelete = emptyList() },
            title = { Text(if (count == 1) "Eliminar foto" else "Eliminar $count fotos") },
            text = {
                Text(
                    if (count == 1) "¿Seguro que deseas eliminar esta foto? No se puede deshacer."
                    else "¿Seguro que deseas eliminar las $count fotos seleccionadas? No se puede deshacer."
                )
            },
            confirmButton = {
                Button(onClick = {
                    val photos = toDelete
                    toDelete = emptyList()
                    delete(photos)
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = emptyList() }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoItem(
    photo: Photo,
    isSelected: Boolean,
    selecting: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .padding(6.dp)
            .clip(shape)
            .then(
                if (isSelected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, shape)
                else Modifier
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(photo.url)
                .crossfade(true)
                .build(),
            contentDescription = "Foto",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isSelected) 10.dp else 0.dp)
                .clip(shape)
        )
        if (selecting) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = if (isSelected) "Seleccionada" else "No seleccionada",
                tint = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.8f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .size(26.dp)
                    .background(
                        if (isSelected) Color.White else Color.Black.copy(alpha = 0.3f),
                        CircleShape
                    )
            )
        }
    }
}

@Composable
private fun SelectionBar(
    count: Int,
    allSelected: Boolean,
    onCancel: () -> Unit,
    onSelectAll: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onCancel) {
                Icon(Icons.Default.Close, contentDescription = "Cancelar selección")
            }
            Text(
                text = if (count == 1) "1 seleccionada" else "$count seleccionadas",
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onSelectAll) {
                Icon(
                    Icons.Default.SelectAll,
                    contentDescription = if (allSelected) "Quitar selección" else "Seleccionar todas"
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar seleccionadas")
            }
        }
    }
}

/** Visor a pantalla completa de una foto, con botón para regresar y para borrarla. */
@Composable
private fun PhotoViewer(photo: Photo, onClose: () -> Unit, onDelete: () -> Unit) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(photo.url)
                    .crossfade(true)
                    .build(),
                contentDescription = "Foto en pantalla completa",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(Color.Black.copy(alpha = 0.4f))
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar", tint = Color.White)
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Eliminar foto", tint = Color.White)
                }
                Spacer(modifier = Modifier.width(4.dp))
            }
        }
    }
}

@Composable
private fun EmptyGallery() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.AddPhotoAlternate,
            contentDescription = null,
            modifier = Modifier.size(100.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No hay fotos todavía\nToma una o elige de la galería",
            fontSize = 18.sp,
            fontWeight = FontWeight.Thin,
            textAlign = TextAlign.Center
        )
    }
}

private fun Set<String>.toggle(item: String): Set<String> = if (item in this) this - item else this + item

private fun timeStamp(): String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

private fun Context.createImageFile(): File =
    File.createTempFile("${timeStamp()}_camara_", ".jpg", externalCacheDir)

private fun Context.uriFor(file: File): Uri =
    FileProvider.getUriForFile(this, "$packageName.provider", file)
