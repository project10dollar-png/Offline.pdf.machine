package com.project10dollar.pdf24offline

import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PDFBoxResourceLoader.init(applicationContext)
        setContent { MaterialTheme { PdfHome() } }
    }

    @Composable
    private fun PdfHome() {
        var status by remember { mutableStateOf("Siap. Dokumen diproses secara lokal.") }
        var selected by remember { mutableStateOf<Uri?>(null) }
        val scope = rememberCoroutineScope()
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
            selected = it
            if (it != null) status = "PDF dipilih."
        }
        val images = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { list ->
            if (list.isNotEmpty()) scope.launch {
                status = try {
                    createPdfFromImages(list)
                    "PDF berhasil dibuat dari " + list.size + " gambar. Periksa folder file aplikasi."
                } catch (e: Exception) { "Gagal: " + e.message }
            }
        }
        val actions = listOf("Pilih PDF", "PDF ke TXT", "Info PDF", "Gambar ke PDF")
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Text("PDF24 Offline", style = MaterialTheme.typography.headlineMedium)
            Text("Alat PDF lokal • tanpa internet")
            Spacer(Modifier.height(16.dp))
            Card(Modifier.fillMaxWidth()) { Text(status, Modifier.padding(16.dp)) }
            Spacer(Modifier.height(16.dp))
            LazyVerticalGrid(columns = GridCells.Fixed(2), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                items(actions) { action ->
                    ElevatedCard(onClick = {
                        when (action) {
                            "Pilih PDF" -> picker.launch(arrayOf("application/pdf"))
                            "Gambar ke PDF" -> images.launch(arrayOf("image/*"))
                            "PDF ke TXT" -> {
                                val u = selected
                                if (u == null) status = "Pilih PDF terlebih dahulu." else scope.launch {
                                    status = try { extractText(u) } catch (e: Exception) { "Gagal: " + e.message }
                                }
                            }
                            "Info PDF" -> {
                                val u = selected
                                if (u == null) status = "Pilih PDF terlebih dahulu." else scope.launch {
                                    status = try { readInfo(u) } catch (e: Exception) { "Gagal: " + e.message }
                                }
                            }
                        }
                    }) {
                        Column(Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(when(action) { "Gambar ke PDF" -> Icons.Default.Image; "PDF ke TXT" -> Icons.Default.TextSnippet; "Info PDF" -> Icons.Default.Info; else -> Icons.Default.PictureAsPdf }, null)
                            Spacer(Modifier.height(8.dp))
                            Text(action)
                        }
                    }
                }
            }
            Text("Versi 0.1.0 — fondasi awal", style = MaterialTheme.typography.labelSmall)
        }
    }

    private suspend fun extractText(uri: Uri): String = withContext(Dispatchers.IO) {
        val input = contentResolver.openInputStream(uri) ?: error("PDF tidak dapat dibuka")
        val doc = PDDocument.load(input)
        try {
            val text = PDFTextStripper().getText(doc)
            val output = File(getExternalFilesDir(null), "hasil-ekstraksi.txt")
            output.writeText(text)
            "Teks diekstrak: " + text.length + " karakter. Lokasi: " + output.absolutePath
        } finally { doc.close() }
    }

    private suspend fun readInfo(uri: Uri): String = withContext(Dispatchers.IO) {
        val input = contentResolver.openInputStream(uri) ?: error("PDF tidak dapat dibuka")
        val doc = PDDocument.load(input)
        try { "Jumlah halaman: " + doc.numberOfPages + "\nJudul: " + (doc.documentInformation.title ?: "-") } finally { doc.close() }
    }

    private suspend fun createPdfFromImages(uris: List<Uri>) = withContext(Dispatchers.IO) {
        val pdf = PdfDocument()
        try {
            uris.forEachIndexed { index, uri ->
                val bitmap = contentResolver.openInputStream(uri).use { android.graphics.BitmapFactory.decodeStream(it) } ?: error("Gambar tidak dapat dibaca")
                val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width.coerceAtLeast(1), bitmap.height.coerceAtLeast(1), index + 1).create()
                val page = pdf.startPage(pageInfo)
                page.canvas.drawBitmap(bitmap, 0f, 0f, null)
                pdf.finishPage(page)
                bitmap.recycle()
            }
            val out = File(getExternalFilesDir(null), "gambar-menjadi-pdf.pdf")
            FileOutputStream(out).use { pdf.writeTo(it) }
        } finally { pdf.close() }
    }
}
