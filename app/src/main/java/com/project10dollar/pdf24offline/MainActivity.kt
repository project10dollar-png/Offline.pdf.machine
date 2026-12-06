package com.project10dollar.pdf24offline

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PdfReaderScreen() }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun PdfReaderScreen() {
        var renderer by remember { mutableStateOf<PdfRenderer?>(null) }
        var pageIndex by remember { mutableIntStateOf(0) }
        var pageCount by remember { mutableIntStateOf(0) }
        var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
        var documentName by remember { mutableStateOf<String?>(null) }
        var errorMessage by remember { mutableStateOf<String?>(null) }
        var loading by remember { mutableStateOf(false) }

        val openPdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                loading = true
                errorMessage = null
                try {
                    val input = contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("File tidak dapat dibuka.")
                    val tempFile = File(cacheDir, "opened-document.pdf")
                    input.use { source -> FileOutputStream(tempFile).use { target -> source.copyTo(target) } }
                    renderer?.close()
                    val descriptor = android.os.ParcelFileDescriptor.open(tempFile, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
                    renderer = PdfRenderer(descriptor)
                    pageCount = renderer?.pageCount ?: 0
                    pageIndex = 0
                    documentName = queryDisplayName(uri) ?: "Dokumen PDF"
                } catch (e: Exception) {
                    renderer?.close()
                    renderer = null
                    pageCount = 0
                    documentName = null
                    errorMessage = e.localizedMessage ?: "PDF tidak dapat dibuka."
                } finally {
                    loading = false
                }
            }
        }

        DisposableEffect(Unit) {
            onDispose {
                renderer?.close()
                pageBitmap?.recycle()
            }
        }

        LaunchedEffect(renderer, pageIndex) {
            val current = renderer ?: return@LaunchedEffect
            loading = true
            try {
                val rendered = withContext(Dispatchers.IO) {
                    val page = current.openPage(pageIndex)
                    try {
                        val targetWidth = 1400
                        val scale = targetWidth.toFloat() / page.width
                        val bitmap = Bitmap.createBitmap(targetWidth, (page.height * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
                        Canvas(bitmap).drawColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    } finally {
                        page.close()
                    }
                }
                pageBitmap?.recycle()
                pageBitmap = rendered
            } catch (e: Exception) {
                errorMessage = e.localizedMessage ?: "Halaman gagal ditampilkan."
            } finally {
                loading = false
            }
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("PDF Reader")
                            documentName?.let { Text(it, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                        }
                    },
                    actions = {
                        IconButton(onClick = { openPdf.launch(arrayOf("application/pdf")) }) {
                            Icon(Icons.Default.FolderOpen, contentDescription = "Buka PDF")
                        }
                    }
                )
            },
            bottomBar = {
                if (pageCount > 0) {
                    Surface(tonalElevation = 3.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { if (pageIndex > 0) pageIndex-- }, enabled = pageIndex > 0) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Halaman sebelumnya")
                            }
                            Text("${pageIndex + 1} / $pageCount", style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = { if (pageIndex < pageCount - 1) pageIndex++ }, enabled = pageIndex < pageCount - 1) {
                                Icon(Icons.Default.ArrowForward, contentDescription = "Halaman berikutnya")
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.surface)
            ) {
                if (pageCount == 0) {
                    Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(18.dp))
                            Text("Baca dokumen PDF", style = MaterialTheme.typography.headlineSmall)
                            Spacer(Modifier.height(8.dp))
                            Text("Buka file PDF dari perangkat untuk mulai membaca. Dokumen diproses secara lokal.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(22.dp))
                            Button(onClick = { openPdf.launch(arrayOf("application/pdf")) }) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Buka PDF")
                            }
                            errorMessage?.let {
                                Spacer(Modifier.height(16.dp))
                                Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                            }
                        }
                    }
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        if (pageBitmap != null) {
                            Image(
                                bitmap = pageBitmap!!.asImageBitmap(),
                                contentDescription = "Halaman ${pageIndex + 1}",
                                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                                contentScale = ContentScale.FillWidth
                            )
                        } else if (loading) {
                            CircularProgressIndicator(Modifier.align(Alignment.Center))
                        }
                        errorMessage?.let {
                            Text(it, modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index)
            }
        }
        return null
    }
}
