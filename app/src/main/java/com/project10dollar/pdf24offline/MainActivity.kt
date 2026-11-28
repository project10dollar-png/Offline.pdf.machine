package com.project10dollar.pdf24offline

import android.graphics.pdf.PdfDocument

import android.graphics.Matrix
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.provider.DocumentsContract
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import com.google.android.gms.tasks.Task
import java.io.File
import java.security.MessageDigest
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ensureActive

private data class PdfTool(val title: String, val subtitle: String)

@Composable
private fun ExplodingToolCard(
    tool: PdfTool,
    tileColor: Color,
    available: Boolean,
    onAction: () -> Unit
) {
    var exploding by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    val view = LocalView.current

    LaunchedEffect(exploding) {
        if (exploding) {
            progress.snapTo(0f)
            progress.animateTo(1f, animationSpec = tween(durationMillis = 500))
            onAction()
            kotlinx.coroutines.delay(120)
            exploding = false
        } else {
            progress.snapTo(0f)
        }
    }

    ElevatedCard(
        onClick = {
            if (!exploding) {
                view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
                exploding = true
            }
        },
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = tileColor)
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = 112.dp)) {
            Column(
                Modifier.fillMaxWidth().padding(14.dp).graphicsLayer {
                    alpha = 1f - progress.value
                    val scale = 1f - (progress.value * 0.22f)
                    scaleX = scale
                    scaleY = scale
                },
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = when (tool.title) {
                        "Gambar ke PDF" -> Icons.Default.Image
                        "PDF ke Word", "Word ke PDF" -> Icons.Default.Description
                        "OCR offline" -> Icons.Default.TextSnippet
                        "Edit & anotasi" -> Icons.Default.Edit
                        "Tanda tangan" -> Icons.Default.Draw
                        "Proteksi PDF" -> Icons.Default.Lock
                        "Pisahkan PDF" -> Icons.Default.ContentCut
                        "Kompres PDF" -> Icons.Default.Compress
                        else -> Icons.Default.PictureAsPdf
                    },
                    contentDescription = null,
                    tint = Color.White
                )
                Text(tool.title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                Text(
                    if (available) "Tersedia sekarang" else "Segera hadir",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }

            if (exploding) {
                Canvas(Modifier.matchParentSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val distance = size.minDimension * 0.72f * progress.value
                    val particleAlpha = 1f - progress.value
                    val particleRadius = 2.2.dp.toPx() * (1f - progress.value * 0.35f)
                    for (i in 0 until 28) {
                        val angle = (i * 2.3999632f)
                        val spread = 0.35f + ((i * 37 % 100) / 100f)
                        val x = cx + kotlin.math.cos(angle) * distance * spread
                        val y = cy + kotlin.math.sin(angle) * distance * spread
                        drawCircle(
                            color = Color.White.copy(alpha = particleAlpha),
                            radius = particleRadius,
                            center = androidx.compose.ui.geometry.Offset(x, y)
                        )
                    }
                }
            }
        }
    }
}


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PDFBoxResourceLoader.init(applicationContext)
        setContent { MaterialTheme { PdfHome() } }
    }

    @Composable
    private fun PdfHome() {
        var status by remember { mutableStateOf("Semua pemrosesan dilakukan di perangkat ini.") }
        var selected by remember { mutableStateOf<Uri?>(null) }
        var pendingImages by remember { mutableStateOf<List<Uri>>(emptyList()) }
        var pendingExtractedText by remember { mutableStateOf("") }
        var readingPdf by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        val pdfSavePicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { destination ->
            val sources = pendingImages
            pendingImages = emptyList()
            if (destination != null && sources.isNotEmpty()) scope.launch {
                status = try {
                    createPdfFromImages(sources, destination)
                    "PDF berhasil dibuat dan disimpan di lokasi yang kamu pilih."
                } catch (e: Exception) { "Gagal membuat PDF: " + (e.message ?: "kesalahan tidak diketahui") }
            } else if (destination == null) {
                status = "Penyimpanan dibatalkan. Dokumen sumber tidak diubah."
            }
        }
        val textSavePicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { destination ->
            if (destination != null) scope.launch {
                status = try {
                    val text = pendingExtractedText
                    withContext(Dispatchers.IO) {
                        contentResolver.openOutputStream(destination, "w")?.bufferedWriter(Charsets.UTF_8)?.use { it.write(text) }
                            ?: error("Lokasi penyimpanan tidak dapat dibuka")
                    }
                    "Hasil ekstraksi teks berhasil disimpan di lokasi pilihanmu."
                } catch (e: Exception) { "Gagal menyimpan teks: " + (e.message ?: "kesalahan tidak diketahui") }
            } else {
                status = "Penyimpanan dibatalkan."
            }
        }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
            selected = it
            if (it != null) status = "Dokumen PDF berhasil dipilih."
        }
        val images = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { list ->
            if (list.isNotEmpty()) {
                pendingImages = list
                pdfSavePicker.launch("gambar-menjadi-pdf.pdf")
            }
        }

        val tools = listOf(
            PdfTool("Gabungkan PDF", "Satukan beberapa dokumen"),
            PdfTool("Pisahkan PDF", "Ambil halaman tertentu"),
            PdfTool("Kompres PDF", "Kurangi ukuran file"),
            PdfTool("PDF ke Word", "Konversi dokumen"),
            PdfTool("Word ke PDF", "Buat PDF dari Word"),
            PdfTool("Gambar ke PDF", "Ubah foto menjadi PDF"),
            PdfTool("OCR offline", "Kenali teks dari scan"),
            PdfTool("Edit & anotasi", "Tandai dan isi dokumen"),
            PdfTool("Tanda tangan", "Bubuhkan tanda tangan"),
            PdfTool("Proteksi PDF", "Atur kata sandi dokumen")
        )

        Column(
            Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Text("Offline PDF Machine", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(4.dp))
            Text("Pemrosesan lokal • kamu menentukan lokasi hasil akhir", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(14.dp))

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("Dokumen Anda", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (selected == null) "Belum ada PDF yang dipilih" else "Satu dokumen PDF telah dipilih",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { picker.launch(arrayOf("application/pdf")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Pilih dokumen PDF")
                    }
                    if (selected != null) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = {
                                    if (!readingPdf) scope.launch {
                                        readingPdf = true
                                        status = "Membaca PDF di background…"
                                        try {
                                            val result = extractTextOptimized(selected!!) { done, total, scanned ->
                                                status = "Membaca halaman " + done + "/" + total + " • OCR pada " + scanned + " halaman scan"
                                            }
                                            pendingExtractedText = result.text
                                            status = if (result.fromCache) "Hasil dibuka dari cache • " + result.pageCount + " halaman."
                                                else "Selesai • " + result.pageCount + " halaman • OCR " + result.scannedPages + " halaman scan."
                                            textSavePicker.launch("hasil-ekstraksi.txt")
                                        } catch (e: Exception) {
                                            status = "Gagal membaca PDF: " + (e.message ?: "kesalahan")
                                        } finally {
                                            readingPdf = false
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Ekstrak teks") }
                            TextButton(
                                onClick = { if (!readingPdf) scope.launch {
                                    readingPdf = true
                                    status = "Membaca informasi PDF…"
                                    try { status = readInfo(selected!!) }
                                    catch (e: Exception) { status = "Gagal: " + (e.message ?: "kesalahan") }
                                    finally { readingPdf = false }
                                } },
                                modifier = Modifier.weight(1f)
                            ) { Text("Info PDF") }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("Semua alat", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(tools) { tool ->
                    val available = tool.title == "Gambar ke PDF"
                    val tileColor = when (tool.title) {
                        "Gabungkan PDF" -> Color(0xFF2563EB)
                        "Pisahkan PDF" -> Color(0xFF0D9488)
                        "Kompres PDF" -> Color(0xFF7C3AED)
                        "PDF ke Word" -> Color(0xFF2563A6)
                        "Word ke PDF" -> Color(0xFF0891B2)
                        "Gambar ke PDF" -> Color(0xFF16A34A)
                        "OCR offline" -> Color(0xFFCA8A04)
                        "Edit & anotasi" -> Color(0xFFDB6B18)
                        "Tanda tangan" -> Color(0xFFDB2777)
                        else -> Color(0xFF475569)
                    }
                    ExplodingToolCard(
                        tool = tool,
                        tileColor = tileColor,
                        available = available,
                        onAction = {
                            if (available) {
                                images.launch(arrayOf("image/*"))
                            } else {
                                status = "${tool.title}: fitur ini ditampilkan di dashboard dan sedang dalam pengembangan."
                            }
                        }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Card(Modifier.fillMaxWidth()) {
                Text(status, Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(6.dp))
            Text("Versi 0.2.0 • pemrosesan lokal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    private data class ExtractionResult(
        val text: String,
        val pageCount: Int,
        val scannedPages: Int,
        val fromCache: Boolean
    )

    private suspend fun extractTextOptimized(
        uri: Uri,
        onProgress: (Int, Int, Int) -> Unit
    ): ExtractionResult = withContext(Dispatchers.IO) {
        val metadata = queryDocumentMetadata(uri)
        val cacheFile = File(cacheDir, "pdf-text-cache/" + cacheKey(uri) + ".txt")
        if (cacheFile.isFile && cacheFile.length() > 0L) {
            val cached = cacheFile.readText(Charsets.UTF_8)
            val marker = metadata.first + "\n"
            if (cached.startsWith(marker)) {
                val pageCountLineEnd = cached.indexOf('\n', marker.length)
                if (pageCountLineEnd > marker.length) {
                    val cachedPageCount = cached.substring(marker.length, pageCountLineEnd).toIntOrNull() ?: -1
                    return@withContext ExtractionResult(cached.substring(pageCountLineEnd + 1), cachedPageCount, 0, true)
                }
            }
        }

        val input = contentResolver.openInputStream(uri) ?: error("PDF tidak dapat dibuka")
        val document = PDDocument.load(input, MemoryUsageSetting.setupTempFileOnly())
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        var renderer: PdfRenderer? = null
        var descriptor: ParcelFileDescriptor? = null
        var scannedPages = 0
        val output = StringBuilder()
        try {
            val pageCount = document.numberOfPages
            val stripper = PDFTextStripper()
            for (pageNumber in 1..pageCount) {
                kotlinx.coroutines.currentCoroutineContext().ensureActive()
                stripper.startPage = pageNumber
                stripper.endPage = pageNumber
                val embeddedText = stripper.getText(document).trim()
                if (embeddedText.isNotBlank()) {
                    output.append(embeddedText)
                } else {
                    if (renderer == null) {
                        descriptor = contentResolver.openFileDescriptor(uri, "r")
                            ?: error("PDF tidak dapat dirender untuk OCR")
                        renderer = PdfRenderer(descriptor!!)
                    }
                    val page = renderer!!.openPage(pageNumber - 1)
                    try {
                        val scale = (1600f / maxOf(page.width, page.height).toFloat()).coerceAtMost(1f)
                        val bitmap = Bitmap.createBitmap(
                            (page.width * scale).toInt().coerceAtLeast(1),
                            (page.height * scale).toInt().coerceAtLeast(1),
                            Bitmap.Config.ARGB_8888
                        )
                        try {
                            val matrix = Matrix().apply { postScale(scale, scale) }
                            page.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val recognized = recognizer.process(InputImage.fromBitmap(bitmap, 0)).awaitResult()
                            output.append(recognized.text.trim())
                            scannedPages++
                        } finally {
                            bitmap.recycle()
                        }
                    } finally {
                        page.close()
                    }
                }
                output.append("\n\n")
                withContext(Dispatchers.Main) { onProgress(pageNumber, pageCount, scannedPages) }
            }
            val text = output.toString().trim()
            cacheFile.parentFile?.mkdirs()
            prunePdfTextCache(cacheFile.parentFile!!)
            cacheFile.writeText(metadata.first + "\n" + pageCount + "\n" + text, Charsets.UTF_8)
            ExtractionResult(text, pageCount, scannedPages, false)
        } finally {
            renderer?.close()
            descriptor?.close()
            recognizer.close()
            document.close()
        }
    }

    private suspend fun <T> Task<T>.awaitResult(): T =
        suspendCancellableCoroutine { continuation ->
            addOnSuccessListener { value ->
                if (continuation.isActive) continuation.resume(value)
            }
            addOnFailureListener { error ->
                if (continuation.isActive) continuation.resumeWithException(error)
            }
            addOnCanceledListener { continuation.cancel() }
        }

    private fun queryDocumentMetadata(uri: Uri): Pair<String, Int> {
        var size = -1L
        var modified = -1L
        contentResolver.query(
            uri,
            arrayOf(OpenableColumns.SIZE, DocumentsContract.Document.COLUMN_LAST_MODIFIED),
            null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                val modifiedIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
                if (modifiedIndex >= 0 && !cursor.isNull(modifiedIndex)) modified = cursor.getLong(modifiedIndex)
            }
        }
        val signature = size.toString() + ":" + modified.toString()
        return signature to 0
    }

    private fun cacheKey(uri: Uri): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(uri.toString().toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }

    private fun prunePdfTextCache(directory: File) {
        val files = directory.listFiles()?.filter { it.isFile }?.sortedBy { it.lastModified() } ?: return
        var total = files.sumOf { it.length() }
        val limit = 20L * 1024L * 1024L
        for (file in files) {
            if (total <= limit) break
            total -= file.length()
            file.delete()
        }
    }

    private suspend fun readInfo(uri: Uri): String = withContext(Dispatchers.IO) {
        val input = contentResolver.openInputStream(uri) ?: error("PDF tidak dapat dibuka")
        val doc = PDDocument.load(input, MemoryUsageSetting.setupTempFileOnly())
        try { "Jumlah halaman: " + doc.numberOfPages + "\nJudul: " + (doc.documentInformation.title ?: "-") } finally { doc.close() }
    }

    private suspend fun createPdfFromImages(uris: List<Uri>, destination: Uri) = withContext(Dispatchers.IO) {
        val pdf = PdfDocument()
        try {
            uris.forEachIndexed { index, uri ->
                val stream = contentResolver.openInputStream(uri) ?: error("Gambar tidak dapat dibaca")
                val bitmap = stream.use { android.graphics.BitmapFactory.decodeStream(it) } ?: error("Gambar tidak dapat dibaca")
                val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width.coerceAtLeast(1), bitmap.height.coerceAtLeast(1), index + 1).create()
                val page = pdf.startPage(pageInfo)
                page.canvas.drawBitmap(bitmap, 0f, 0f, null)
                pdf.finishPage(page)
                bitmap.recycle()
            }
            val out = contentResolver.openOutputStream(destination, "w") ?: error("Lokasi penyimpanan tidak dapat dibuka")
            out.use { pdf.writeTo(it) }
        } finally { pdf.close() }
    }
}
