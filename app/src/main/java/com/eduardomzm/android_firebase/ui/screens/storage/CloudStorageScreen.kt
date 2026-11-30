package com.eduardomzm.android_firebase.ui.screens.storage

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.eduardomzm.android_firebase.utils.AuthRes
import com.eduardomzm.android_firebase.utils.CloudStorageManager
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CloudStorageScreen(storage: CloudStorageManager) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val gallery by storage.gallery.collectAsState()
    var loading by remember { mutableStateOf(gallery.isEmpty()) }
    var uploading by remember { mutableStateOf(false) }
    // Archivo temporal donde la cámara guarda la foto antes de subirla
    var pendingPhoto by remember { mutableStateOf<File?>(null) }

    suspend fun refreshGallery() {
        val result = storage.refreshGallery()
        if (result is AuthRes.Error) {
            Toast.makeText(context, "No se pudieron cargar las fotos", Toast.LENGTH_SHORT).show()
        }
        loading = false
    }

    fun upload(fileName: String, uri: Uri) {
        scope.launch {
            uploading = true
            when (val result = storage.uploadFile(fileName, uri)) {
                is AuthRes.Success -> {
                    Toast.makeText(context, "Foto subida", Toast.LENGTH_SHORT).show()
                    refreshGallery()
                }
                is AuthRes.Error -> Toast.makeText(context, result.errorMessage, Toast.LENGTH_LONG).show()
            }
            uploading = false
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
        floatingActionButton = {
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
    ) { contentPadding ->
        Box(
            modifier = Modifier
                .padding(contentPadding)
                .fillMaxSize()
        ) {
            if (gallery.isEmpty() && loading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (gallery.isEmpty()) {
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
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(gallery.size) { index ->
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(gallery[index])
                                .crossfade(true)
                                .build(),
                            contentDescription = "Foto ${index + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            }
            if (uploading && !(gallery.isEmpty() && loading)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

private fun timeStamp(): String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

private fun Context.createImageFile(): File =
    File.createTempFile("${timeStamp()}_camara_", ".jpg", externalCacheDir)

private fun Context.uriFor(file: File): Uri =
    FileProvider.getUriForFile(this, "$packageName.provider", file)
