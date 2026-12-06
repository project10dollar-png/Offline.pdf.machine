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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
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
        val prefs = remember { getSharedPreferences("pdf_reader_ai", MODE_PRIVATE) }
        var renderer by remember { mutableStateOf<PdfRenderer?>(null) }
        var currentFile by remember { mutableStateOf<File?>(null) }
        var pageIndex by remember { mutableIntStateOf(0) }
        var pageCount by remember { mutableIntStateOf(0) }
        var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
        var documentName by remember { mutableStateOf<String?>(null) }
        var documentText by remember { mutableStateOf("") }
        var ocrStatus by remember { mutableStateOf("Teks dokumen belum diekstrak.") }
        var answer by remember { mutableStateOf("") }
        var question by remember { mutableStateOf("") }
        var endpoint by remember { mutableStateOf(prefs.getString("endpoint", "https://api.openai.com/v1/chat/completions") ?: "") }
        var apiKey by remember { mutableStateOf(prefs.getString("api_key", "") ?: "") }
        var model by remember { mutableStateOf(prefs.getString("model", "gpt-4o-mini") ?: "") }
        var showAiSettings by remember { mutableStateOf(false) }
        var busy by remember { mutableStateOf(false) }
        var busyLabel by remember { mutableStateOf("") }
        var errorMessage by remember { mutableStateOf<String?>(null) }
        var updateInfo by remember { mutableStateOf<AppUpdate?>(null) }
        var updateMessage by remember { mutableStateOf("") }
        var updateBusy by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()

        fun checkForUpdates() {
            scope.launch {
                updateBusy = true
                updateMessage = "Memeriksa pembaruan…"
                try {
                    when (val result = UpdateManager.check(this@MainActivity)) {
                        UpdateCheck.NotConfigured -> updateMessage = "Pembaruan belum dikonfigurasi oleh pengelola aplikasi."
                        UpdateCheck.UpToDate -> {
                            updateInfo = null
                            updateMessage = "Aplikasi sudah menggunakan versi terbaru."
                        }
                        is UpdateCheck.Available -> {
                            updateInfo = result.update
                            updateMessage = "Pembaruan versi ${result.update.versionName} tersedia."
                        }
                    }
                } catch (e: Exception) {
                    updateMessage = e.localizedMessage ?: "Tidak dapat memeriksa pembaruan."
                } finally {
                    updateBusy = false
                }
            }
        }

        fun installAvailableUpdate() {
            val update = updateInfo ?: return
            scope.launch {
                updateBusy = true
                updateMessage = "Mengunduh dan memverifikasi APK…"
                try {
                    UpdateManager.downloadAndInstall(this@MainActivity, update)
                    updateMessage = "Jika izin pemasangan baru saja diaktifkan, tekan Perbarui lagi."
                } catch (e: Exception) {
                    updateMessage = e.localizedMessage ?: "Pembaruan gagal dipasang."
                } finally {
                    updateBusy = false
                }
            }
        }

        LaunchedEffect(Unit) { checkForUpdates() }

        val openPdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                scope.launch {
                    busy = true
                    busyLabel = "Membuka PDF…"
                    errorMessage = null
                    try {
                        val tempFile = withContext(Dispatchers.IO) {
                            val input = contentResolver.openInputStream(uri)
                                ?: throw IllegalStateException("File tidak dapat dibuka.")
                            val target = File(cacheDir, "opened-document.pdf")
                            input.use { source -> FileOutputStream(target).use { output -> source.copyTo(output) } }
                            target
                        }
                        val descriptor = android.os.ParcelFileDescriptor.open(tempFile, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
                        val newRenderer = PdfRenderer(descriptor)
                        renderer?.close()
                        renderer = newRenderer
                        currentFile = tempFile
                        pageCount = newRenderer.pageCount
                        pageIndex = 0
                        documentName = queryDisplayName(uri) ?: "Dokumen PDF"
                        documentText = ""
                        answer = ""
                        ocrStatus = "PDF siap. Jalankan OCR untuk membaca teks, termasuk halaman hasil scan."
                    } catch (e: Exception) {
                        errorMessage = e.localizedMessage ?: "PDF tidak dapat dibuka."
                    } finally {
                        busy = false
                        busyLabel = ""
                    }
                }
            }
        }

        DisposableEffect(renderer) {
            val activeRenderer = renderer
            onDispose { activeRenderer?.close() }
        }

        LaunchedEffect(renderer, pageIndex) {
            val current = renderer ?: return@LaunchedEffect
            try {
                val rendered = withContext(Dispatchers.IO) {
                    val page = current.openPage(pageIndex)
                    try {
                        val width = 1400
                        val height = (page.height.toFloat() * width / page.width).toInt().coerceAtLeast(1)
                        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmap ->
                            Canvas(bitmap).drawColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        }
                    } finally { page.close() }
                }
                pageBitmap?.recycle()
                pageBitmap = rendered
            } catch (e: Exception) {
                errorMessage = e.localizedMessage ?: "Halaman gagal ditampilkan."
            }
        }

        fun runAi(instruction: String) {
            if (documentText.isBlank()) {
                errorMessage = "Jalankan OCR dokumen terlebih dahulu."
                return
            }
            scope.launch {
                busy = true
                busyLabel = "AI sedang membaca dan menganalisis dokumen…"
                errorMessage = null
                answer = ""
                try {
                    answer = AiAssistant.respond(AiConfig(endpoint.trim(), apiKey.trim(), model.trim()), documentText, instruction)
                } catch (e: Exception) {
                    errorMessage = e.localizedMessage ?: "Permintaan AI gagal."
                } finally {
                    busy = false
                    busyLabel = ""
                }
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
                        IconButton(onClick = { showAiSettings = !showAiSettings }) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "Pengaturan AI")
                        }
                        TextButton(onClick = { checkForUpdates() }, enabled = !updateBusy) { Text("Update") }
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
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { if (pageIndex > 0) pageIndex-- }, enabled = pageIndex > 0) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Halaman sebelumnya")
                            }
                            Text("Halaman ${pageIndex + 1} dari $pageCount")
                            IconButton(onClick = { if (pageIndex < pageCount - 1) pageIndex++ }, enabled = pageIndex < pageCount - 1) {
                                Icon(Icons.Default.ArrowForward, contentDescription = "Halaman berikutnya")
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding)
                    .verticalScroll(rememberScrollState()).background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (updateMessage.isNotBlank()) {
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(updateMessage, style = MaterialTheme.typography.bodyMedium)
                            updateInfo?.let { info ->
                                Text(info.releaseNotes, style = MaterialTheme.typography.bodySmall)
                                Button(onClick = { installAvailableUpdate() }, enabled = !updateBusy) {
                                    Text(if (updateBusy) "Memproses…" else "Perbarui sekarang")
                                }
                            }
                            if (updateBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
                        }
                    }
                }
                if (pageCount == 0) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("Baca dan pahami dokumen PDF", style = MaterialTheme.typography.headlineSmall)
                        Text("Pembaca PDF lokal dengan OCR dan asisten AI opsional.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = { openPdf.launch(arrayOf("application/pdf")) }) { Text("Buka PDF") }
                    }
                } else {
                    pageBitmap?.let {
                        Image(bitmap = it.asImageBitmap(), contentDescription = "Halaman ${pageIndex + 1}", modifier = Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val file = currentFile ?: return@Button
                                scope.launch {
                                    busy = true
                                    busyLabel = "OCR berjalan…"
                                    errorMessage = null
                                    ocrStatus = "Mengenali teks halaman…"
                                    try {
                                        documentText = PdfOcrService.extractAllPages(file) { done, total ->
                                            ocrStatus = "Memproses halaman $done dari $total…"
                                        }
                                        ocrStatus = "OCR selesai. ${documentText.length} karakter teks berhasil dikenali."
                                    } catch (e: Exception) {
                                        errorMessage = e.localizedMessage ?: "OCR gagal."
                                        ocrStatus = "OCR tidak selesai."
                                    } finally {
                                        busy = false
                                        busyLabel = ""
                                    }
                                }
                            },
                            enabled = !busy
                        ) {
                            Icon(Icons.Default.DocumentScanner, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Jalankan OCR")
                        }
                        OutlinedButton(onClick = { showAiSettings = !showAiSettings }) { Text("Hubungkan AI") }
                    }
                    Text(ocrStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (showAiSettings) {
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Koneksi AI", style = MaterialTheme.typography.titleMedium)
                                Text("Gunakan penyedia AI yang kompatibel dengan format Chat Completions. API key disimpan di penyimpanan privat aplikasi.", style = MaterialTheme.typography.bodySmall)
                                OutlinedTextField(endpoint, { endpoint = it }, label = { Text("API endpoint HTTPS") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                OutlinedTextField(model, { model = it }, label = { Text("Nama model") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                OutlinedTextField(apiKey, { apiKey = it }, label = { Text("API key") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = {
                                        prefs.edit().putString("endpoint", endpoint.trim()).putString("model", model.trim()).putString("api_key", apiKey.trim()).apply()
                                        showAiSettings = false
                                    }) { Text("Simpan") }
                                    TextButton(onClick = {
                                        apiKey = ""
                                        prefs.edit().remove("api_key").apply()
                                    }) { Text("Hapus API key") }
                                }
                            }
                        }
                    }
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Asisten dokumen AI", style = MaterialTheme.typography.titleMedium)
                            Text("AI dapat menerjemahkan, menjelaskan, merangkum, dan menjawab pertanyaan tentang dokumen panjang. Teks OCR akan dikirim ke penyedia AI saat fitur ini digunakan.", style = MaterialTheme.typography.bodySmall)
                            OutlinedTextField(
                                value = question,
                                onValueChange = { question = it },
                                label = { Text("Tanyakan sesuatu tentang dokumen…") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { runAi("Terjemahkan isi dokumen ke Bahasa Indonesia. Pertahankan struktur, istilah penting, dan makna aslinya.") }, enabled = !busy && documentText.isNotBlank()) { Text("Terjemahkan") }
                                OutlinedButton(onClick = { runAi("Jelaskan isi dokumen secara sistematis, termasuk istilah sulit, gagasan utama, dan konteksnya.") }, enabled = !busy && documentText.isNotBlank()) { Text("Jelaskan") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { runAi("Buat ringkasan menyeluruh dokumen ini dengan bagian-bagian utama, argumen, fakta, dan kesimpulan.") }, enabled = !busy && documentText.isNotBlank()) { Text("Ringkas") }
                                Button(onClick = { runAi(question.ifBlank { "Jelaskan pokok-pokok penting dokumen ini." }) }, enabled = !busy && documentText.isNotBlank()) { Text("Tanya AI") }
                            }
                        }
                    }
                    if (answer.isNotBlank()) {
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp)) {
                                Text("Hasil AI", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(8.dp))
                                Text(answer)
                            }
                        }
                    }
                    if (documentText.isNotBlank()) {
                        Text("Teks hasil OCR", style = MaterialTheme.typography.titleMedium)
                        Text(documentText, style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (busy) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(busyLabel, style = MaterialTheme.typography.bodySmall)
                }
                errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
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
