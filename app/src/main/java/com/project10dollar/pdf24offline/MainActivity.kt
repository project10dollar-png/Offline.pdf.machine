package com.project10dollar.pdf24offline

import android.graphics.pdf.PdfDocument

import android.graphics.Matrix
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream.AppendMode
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import android.graphics.Typeface
import java.util.zip.ZipInputStream
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import android.util.Xml
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import android.text.style.TypefaceSpan
import android.text.style.LeadingMarginSpan
import android.text.style.ForegroundColorSpan
import android.text.style.AbsoluteSizeSpan
import android.text.style.AlignmentSpan
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import org.apache.poi.hwpf.HWPFDocument
import org.apache.poi.hwpf.extractor.WordExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ensureActive

private data class PdfTool(val title: String, val subtitle: String)

private fun tr(value: String, language: String): String {
        if (language == "id") return value
        val en = mapOf("Beranda" to "Home", "Dokumen" to "Documents", "Riwayat" to "History", "Pengaturan" to "Settings", "Semua alat" to "All tools", "Tersedia sekarang" to "Available now", "Segera hadir" to "Coming soon", "Gabungkan PDF" to "Merge PDF", "Pisahkan PDF" to "Split PDF", "Kompres PDF" to "Compress PDF", "PDF ke Word" to "PDF to Word", "Word ke PDF" to "Word to PDF", "Gambar ke PDF" to "Image to PDF", "OCR offline" to "Offline OCR", "Edit & anotasi" to "Edit & annotate", "Tanda tangan" to "Sign PDF", "Proteksi PDF" to "Protect PDF", "Bahasa antarmuka" to "Interface language", "Teks anotasi" to "Annotation text")
        val es = mapOf("Beranda" to "Inicio", "Dokumen" to "Documentos", "Riwayat" to "Historial", "Pengaturan" to "Ajustes", "Semua alat" to "Todas las herramientas", "Tersedia sekarang" to "Disponible ahora", "Segera hadir" to "Próximamente", "Gabungkan PDF" to "Unir PDF", "Pisahkan PDF" to "Dividir PDF", "Kompres PDF" to "Comprimir PDF", "PDF ke Word" to "PDF a Word", "Word ke PDF" to "Word a PDF", "Gambar ke PDF" to "Imagen a PDF", "OCR offline" to "OCR sin conexión", "Edit & anotasi" to "Editar y anotar", "Tanda tangan" to "Firmar PDF", "Proteksi PDF" to "Proteger PDF", "Bahasa antarmuka" to "Idioma de la interfaz", "Teks anotasi" to "Texto de anotación")
        val enMore = mapOf("Satukan beberapa dokumen" to "Combine multiple documents", "Ambil halaman tertentu" to "Extract selected pages", "Kurangi ukuran file" to "Reduce file size", "Konversi dokumen" to "Convert document", "Buat PDF dari Word" to "Create PDF from Word", "Ubah foto menjadi PDF" to "Turn images into PDF", "Kenali teks dari scan" to "Recognize text in scans", "Tandai dan isi dokumen" to "Mark up and fill documents", "Bubuhkan tanda tangan" to "Add a signature", "Atur kata sandi dokumen" to "Set a document password", "Pengaturan proses" to "Process settings", "Kualitas rendah mengurangi resolusi dan ukuran file. Halaman dikonversi menjadi gambar; teks hasil tidak lagi dapat dipilih atau dicari." to "Lower quality reduces resolution and file size. Pages are rasterized, so text is no longer selectable or searchable.", "Sumber gambar dipilih dari penyimpanan; file asli tidak diubah." to "Images are selected from storage; originals remain unchanged.", "Halaman yang akan diambil" to "Pages to extract", "Contoh: 1-3, 5, 8-10" to "Example: 1-3, 5, 8-10", "Kata sandi untuk membuka PDF" to "Password to open PDF", "Minimal 6 karakter. Diproses di perangkat." to "At least 6 characters. Processed on this device.", "Ketik catatan yang ingin ditambahkan ke PDF" to "Type a note to add to the PDF", "Gambar anotasi atau sorotan di area berikut:" to "Draw an annotation or highlight below:", "Hapus anotasi" to "Clear annotation", "Halaman anotasi (contoh: 1)" to "Annotation page (e.g. 1)", "Gambar tanda tangan di area berikut:" to "Draw your signature below:", "Hapus goresan" to "Clear strokes", "Halaman tanda tangan (contoh: 1)" to "Signature page (e.g. 1)", "Pilih dokumen dan atur opsi sebelum menjalankan proses." to "Choose a document and set options before running.", "File yang dipilih" to "Selected files", "Belum ada file. Pilih file untuk memulai." to "No files selected. Choose a file to begin.", "Urutan: pilih file → pilih lokasi hasil → jalankan. File asli tidak diubah." to "Flow: choose files → choose output location → run. Original files are unchanged.", "Pilih PDF dari penyimpanan perangkat. Tidak ada vault tersembunyi atau unggahan." to "Choose a PDF from device storage. No hidden vault or uploads.", "Pilih dokumen dari perangkat" to "Choose a document from device", "Baca PDF" to "Read PDF", "Ekstrak teks / OCR" to "Extract text / OCR", "Informasi dokumen" to "Document information", "Riwayat aktivitas" to "Activity history", "Riwayat lokal di perangkat ini." to "Local history on this device.", "Belum ada aktivitas." to "No activity yet.", "Hapus riwayat" to "Clear history", "Privasi dokumen" to "Document privacy", "Pemrosesan berlangsung di perangkat; tidak ada unggahan otomatis." to "Processing stays on this device; nothing is uploaded automatically.", "Penyimpanan" to "Storage", "Bersihkan cache ekstraksi" to "Clear extraction cache", "Tutup" to "Close")
        val esMore = mapOf("Satukan beberapa dokumen" to "Unir varios documentos", "Ambil halaman tertentu" to "Extraer páginas específicas", "Kurangi ukuran file" to "Reducir el tamaño del archivo", "Konversi dokumen" to "Convertir documento", "Buat PDF dari Word" to "Crear PDF desde Word", "Ubah foto menjadi PDF" to "Convertir imágenes a PDF", "Kenali teks dari scan" to "Reconocer texto escaneado", "Tandai dan isi dokumen" to "Marcar y rellenar documentos", "Bubuhkan tanda tangan" to "Añadir una firma", "Atur kata sandi dokumen" to "Establecer contraseña del documento", "Pengaturan proses" to "Ajustes del proceso", "Halaman yang akan diambil" to "Páginas que se extraerán", "Contoh: 1-3, 5, 8-10" to "Ejemplo: 1-3, 5, 8-10", "Kata sandi untuk membuka PDF" to "Contraseña para abrir el PDF", "Minimal 6 karakter. Diproses di perangkat." to "Mínimo 6 caracteres. Se procesa en este dispositivo.", "Ketik catatan yang ingin ditambahkan ke PDF" to "Escribe una nota para añadir al PDF", "Gambar anotasi atau sorotan di area berikut:" to "Dibuja una anotación o resaltado abajo:", "Hapus anotasi" to "Borrar anotación", "Halaman anotasi (contoh: 1)" to "Página de anotación (p. ej., 1)", "Gambar tanda tangan di area berikut:" to "Dibuja tu firma abajo:", "Hapus goresan" to "Borrar trazos", "Halaman tanda tangan (contoh: 1)" to "Página de firma (p. ej., 1)", "Pilih dokumen dan atur opsi sebelum menjalankan proses." to "Elige un documento y configura las opciones antes de ejecutar.", "File yang dipilih" to "Archivos seleccionados", "Belum ada file. Pilih file untuk memulai." to "No hay archivos. Elige un archivo para comenzar.", "Urutan: pilih file → pilih lokasi hasil → jalankan. File asli tidak diubah." to "Pasos: elegir archivos → ubicación de salida → ejecutar. Los originales no se modifican.", "Pilih PDF dari penyimpanan perangkat. Tidak ada vault tersembunyi atau unggahan." to "Elige un PDF del dispositivo. No hay bóveda oculta ni cargas.", "Pilih dokumen dari perangkat" to "Elegir documento del dispositivo", "Baca PDF" to "Leer PDF", "Ekstrak teks / OCR" to "Extraer texto / OCR", "Informasi dokumen" to "Información del documento", "Riwayat aktivitas" to "Historial de actividad", "Riwayat lokal di perangkat ini." to "Historial local en este dispositivo.", "Belum ada aktivitas." to "Todavía no hay actividad.", "Hapus riwayat" to "Borrar historial", "Privasi dokumen" to "Privacidad de documentos", "Pemrosesan berlangsung di perangkat; tidak ada unggahan otomatis." to "El procesamiento ocurre en el dispositivo; no se carga nada automáticamente.", "Penyimpanan" to "Almacenamiento", "Bersihkan cache ekstraksi" to "Borrar caché de extracción", "Tutup" to "Cerrar")
                val extraEn = mapOf(
            "Privasi lokal • file tetap dalam kendalimu" to "Local privacy • your files stay in your control",
            "Offline dan privat" to "Offline and private",
            "Kembali" to "Back", "dari" to "of", "Kualitas hasil" to "Output quality", "Kualitas gambar" to "Image quality", "Pratinjau halaman PDF" to "PDF page preview",
            "File" to "File",
            "Siap diproses" to "Ready to process",
            "Hasil: " to "Output: ",
            "Belum memilih lokasi penyimpanan" to "No output location selected",
            "Pilih file" to "Choose files",
            "Ganti file" to "Change files",
            "Hapus file terpilih" to "Remove selected files",
            "Pilih lokasi penyimpanan" to "Choose output location",
            "Jalankan proses" to "Run process",
            "Catatan: hanya fitur yang sudah tersedia yang akan mengeksekusi proses. Fitur lain tidak akan mengubah file sumber." to "Note: only implemented tools will run. Other tools will not modify source files.",
            "Belum ada dokumen aktif" to "No active document",
            "Satu dokumen PDF dipilih" to "One PDF selected",
            "Lokasi penyimpanan hasil selalu dipilih melalui pemilih file Android saat ekspor." to "Choose the output location using Android's file picker when exporting.",
            "Aplikasi tidak membuat Document Vault. Kamu memilih sendiri lokasi setiap hasil ekspor." to "The app does not create a Document Vault. You choose where each export is saved.",
            "Cache teks sementara disimpan di cache privat aplikasi dan dapat dihapus oleh sistem." to "Temporary extracted text is stored in the app's private cache and can be cleared.",
            "Kualitas kompresi default: " to "Default compression quality: ",
            "Kualitas gambar default: " to "Default image quality: ",
            "Status cache: " to "Cache status: ",
            "sedang dibersihkan" to "being cleared",
            "kosong" to "empty",
            "berisi data" to "contains data",
            "Pembaca PDF" to "PDF Reader",
            "Halaman " to "Page ",
            " dari " to " of ",
            "Pratinjau halaman PDF" to "PDF page preview",
            "Pilih folder output" to "Choose output folder",
            "Folder output" to "Output folder",
            "Folder output dipilih" to "Output folder selected",
            "Belum ada folder output" to "No output folder selected",
            "Aktivitas lokal" to "Local activity",
            "Semua pemrosesan dilakukan di perangkat ini." to "All processing is performed on this device.",
            "Folder output default berhasil dipilih." to "Default output folder selected successfully.",
            "PDF berhasil dibuat dan disimpan di lokasi yang kamu pilih." to "PDF created and saved to your chosen location.",
            "Penyimpanan dibatalkan. Dokumen sumber tidak diubah." to "Save cancelled. The source document was not changed.",
            "Hasil ekstraksi teks berhasil disimpan di lokasi pilihanmu." to "Extracted text saved to your chosen location.",
            "Penyimpanan dibatalkan." to "Save cancelled.",
            "File berhasil dipilih. Tentukan lokasi hasil, lalu jalankan proses." to "File selected. Choose an output location, then run the process.",
            "Dokumen Word dipilih. Tentukan lokasi hasil, lalu jalankan proses." to "Word document selected. Choose an output location, then run the process.",
            "Lokasi penyimpanan hasil sudah dipilih." to "Output location selected.",
            "Lokasi penyimpanan Word sudah dipilih." to "Word output location selected.",
            "Lokasi penyimpanan teks sudah dipilih." to "Text output location selected.",
            "Pilih minimal dua file PDF untuk digabungkan." to "Select at least two PDF files to merge.",
            "Pilih file terlebih dahulu." to "Select files first.",
            "Pilih folder output atau lokasi penyimpanan hasil terlebih dahulu." to "Choose an output folder or output location first.",
            "Fitur belum tersedia." to "This feature is not available yet.",
            "Memproses " to "Processing ",
            " secara lokal…" to " locally…",
            " selesai. Hasil disimpan di lokasi pilihanmu." to " completed. The result was saved to your chosen location.",
            "Proses gagal: " to "Process failed: ",
            "Membaca PDF di background…" to "Reading PDF in the background…",
            "Hasil dibuka dari cache • " to "Result loaded from cache • ",
            " halaman." to " pages.",
            "Selesai • " to "Completed • ",
            " halaman • OCR " to " pages • OCR ",
            " halaman scan." to " scanned pages.",
            "Gagal membaca PDF: " to "Failed to read PDF: ",
            "Tidak dapat membuka pratinjau: " to "Unable to open preview: ",
            "Gagal merender halaman: " to "Failed to render page: ",
            "Sedang membersihkan cache ekstraksi…" to "Clearing extraction cache…",
            "Cache ekstraksi berhasil dibersihkan dan diverifikasi kosong." to "Extraction cache cleared and verified empty.",
            "Masih ada item cache yang belum terhapus." to "Some cache items could not be deleted.",
            "Gagal membersihkan cache: " to "Failed to clear cache: "
        )
        val extraEs = mapOf(
            "Privasi lokal • file tetap dalam kendalimu" to "Privacidad local • tus archivos siguen bajo tu control",
            "Offline dan privat" to "Sin conexión y privado",
            "Kembali" to "Atrás", "dari" to "de", "Kualitas hasil" to "Calidad del resultado", "Kualitas gambar" to "Calidad de imagen", "Pratinjau halaman PDF" to "Vista previa de página PDF",
            "File" to "Archivo",
            "Siap diproses" to "Listo para procesar",
            "Hasil: " to "Resultado: ",
            "Belum memilih lokasi penyimpanan" to "No se ha elegido una ubicación de salida",
            "Pilih file" to "Elegir archivos",
            "Ganti file" to "Cambiar archivos",
            "Hapus file terpilih" to "Eliminar archivos seleccionados",
            "Pilih lokasi penyimpanan" to "Elegir ubicación de salida",
            "Jalankan proses" to "Ejecutar proceso",
            "Catatan: hanya fitur yang sudah tersedia yang akan mengeksekusi proses. Fitur lain tidak akan mengubah file sumber." to "Nota: solo se ejecutarán las herramientas implementadas. Las demás no modificarán los archivos originales.",
            "Belum ada dokumen aktif" to "No hay ningún documento activo",
            "Satu dokumen PDF dipilih" to "Se ha seleccionado un PDF",
            "Lokasi penyimpanan hasil selalu dipilih melalui pemilih file Android saat ekspor." to "Elige la ubicación de salida mediante el selector de archivos de Android al exportar.",
            "Aplikasi tidak membuat Document Vault. Kamu memilih sendiri lokasi setiap hasil ekspor." to "La aplicación no crea una bóveda de documentos. Tú eliges dónde guardar cada exportación.",
            "Cache teks sementara disimpan di cache privat aplikasi dan dapat dihapus oleh sistem." to "El texto extraído temporal se guarda en la caché privada de la aplicación y se puede borrar.",
            "Kualitas kompresi default: " to "Calidad de compresión predeterminada: ",
            "Kualitas gambar default: " to "Calidad de imagen predeterminada: ",
            "Status cache: " to "Estado de la caché: ",
            "sedang dibersihkan" to "borrándose",
            "kosong" to "vacía",
            "berisi data" to "contiene datos",
            "Pembaca PDF" to "Lector de PDF",
            "Halaman " to "Página ",
            " dari " to " de ",
            "Pratinjau halaman PDF" to "Vista previa de página PDF",
            "Pilih folder output" to "Elegir carpeta de salida",
            "Folder output" to "Carpeta de salida",
            "Folder output dipilih" to "Carpeta de salida seleccionada",
            "Belum ada folder output" to "No hay carpeta de salida",
            "Aktivitas lokal" to "Actividad local",
            "Semua pemrosesan dilakukan di perangkat ini." to "Todo el procesamiento se realiza en este dispositivo.",
            "Folder output default berhasil dipilih." to "La carpeta de salida predeterminada se ha seleccionado correctamente.",
            "PDF berhasil dibuat dan disimpan di lokasi yang kamu pilih." to "El PDF se creó y guardó en la ubicación elegida.",
            "Penyimpanan dibatalkan. Dokumen sumber tidak diubah." to "Guardado cancelado. El documento original no se modificó.",
            "Hasil ekstraksi teks berhasil disimpan di lokasi pilihanmu." to "El texto extraído se guardó en la ubicación elegida.",
            "Penyimpanan dibatalkan." to "Guardado cancelado.",
            "File berhasil dipilih. Tentukan lokasi hasil, lalu jalankan proses." to "Archivo seleccionado. Elige una ubicación de salida y ejecuta el proceso.",
            "Dokumen Word dipilih. Tentukan lokasi hasil, lalu jalankan proses." to "Documento Word seleccionado. Elige una ubicación de salida y ejecuta el proceso.",
            "Lokasi penyimpanan hasil sudah dipilih." to "Ubicación de salida seleccionada.",
            "Lokasi penyimpanan Word sudah dipilih." to "Ubicación de salida de Word seleccionada.",
            "Lokasi penyimpanan teks sudah dipilih." to "Ubicación de salida de texto seleccionada.",
            "Pilih minimal dua file PDF untuk digabungkan." to "Selecciona al menos dos archivos PDF para unirlos.",
            "Pilih file terlebih dahulu." to "Selecciona primero los archivos.",
            "Pilih folder output atau lokasi penyimpanan hasil terlebih dahulu." to "Elige primero una carpeta o ubicación de salida.",
            "Fitur belum tersedia." to "Esta función aún no está disponible.",
            "Memproses " to "Procesando ",
            " secara lokal…" to " localmente…",
            " selesai. Hasil disimpan di lokasi pilihanmu." to " completado. El resultado se guardó en la ubicación elegida.",
            "Proses gagal: " to "Error en el proceso: ",
            "Membaca PDF di background…" to "Leyendo el PDF en segundo plano…",
            "Hasil dibuka dari cache • " to "Resultado abierto desde la caché • ",
            " halaman." to " páginas.",
            "Selesai • " to "Completado • ",
            " halaman • OCR " to " páginas • OCR ",
            " halaman scan." to " páginas escaneadas.",
            "Gagal membaca PDF: " to "Error al leer el PDF: ",
            "Tidak dapat membuka pratinjau: " to "No se puede abrir la vista previa: ",
            "Gagal merender halaman: " to "Error al renderizar la página: ",
            "Sedang membersihkan cache ekstraksi…" to "Borrando la caché de extracción…",
            "Cache ekstraksi berhasil dibersihkan dan diverifikasi kosong." to "La caché de extracción se borró y se verificó que está vacía.",
            "Masih ada item cache yang belum terhapus." to "Quedan elementos de caché sin borrar.",
            "Gagal membersihkan cache: " to "Error al borrar la caché: "
        )
        return if (language == "en") en[value] ?: enMore[value] ?: extraEn[value] ?: value else if (language == "es") es[value] ?: esMore[value] ?: extraEs[value] ?: value else value
    }

private fun translateStatus(value: String, language: String): String {
    if (language == "id") return value
    val exact = tr(value, language)
    if (exact != value) return exact
    val processing = Regex("^Memproses (.+) secara lokal…$").matchEntire(value)
    if (processing != null) return tr("Memproses ", language) + tr(processing.groupValues[1], language) + tr(" secara lokal…", language)
    val completed = Regex("^(.+) selesai\\. Hasil disimpan di lokasi pilihanmu\\.$").matchEntire(value)
    if (completed != null) return tr(completed.groupValues[1], language) + tr(" selesai. Hasil disimpan di lokasi pilihanmu.", language)
    val ocr = Regex("^OCR halaman (\\d+)/(\\d+) • (\\d+) halaman scan$").matchEntire(value)
    if (ocr != null) return "OCR " + (if (language == "en") "page " else "página ") + "${ocr.groupValues[1]}/${ocr.groupValues[2]} • ${ocr.groupValues[3]} " + (if (language == "en") "scanned pages" else "páginas escaneadas")
    val read = Regex("^Membaca halaman (\\d+)/(\\d+) • OCR pada (\\d+) halaman scan$").matchEntire(value)
    if (read != null) return (if (language == "en") "Reading page " else "Leyendo página ") + "${read.groupValues[1]}/${read.groupValues[2]} • OCR on ${read.groupValues[3]} " + (if (language == "en") "scanned pages" else "páginas escaneadas")
    return value
}

@Composable
private fun ExplodingToolCard(
    tool: PdfTool,
    tileColor: Color,
    available: Boolean,
    language: String,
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
                Text(tr(tool.title, language), style = MaterialTheme.typography.titleSmall, color = Color.White)
                Text(
                    if (available) tr("Tersedia sekarang", language) else tr("Segera hadir", language),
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
        var currentTab by remember { mutableStateOf("Beranda") }
        var activeTool by remember { mutableStateOf<PdfTool?>(null) }
        var showViewer by remember { mutableStateOf(false) }
        var viewerPage by remember { mutableIntStateOf(0) }
        var viewerPageCount by remember { mutableIntStateOf(0) }
        var viewerBitmap by remember { mutableStateOf<Bitmap?>(null) }
        var compressionQuality by remember { mutableFloatStateOf(70f) }
        var imageQuality by remember { mutableFloatStateOf(85f) }
        var selectedPages by remember { mutableStateOf("1-") }
        var recentActions by remember { mutableStateOf(listOf<String>()) }
        var pendingOperation by remember { mutableStateOf("") }
        var pendingMergeUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
        var stagedFiles by remember { mutableStateOf<List<Uri>>(emptyList()) }
        var outputDestination by remember { mutableStateOf<Uri?>(null) }
        var outputFolderUri by remember { mutableStateOf<Uri?>(null) }
        var outputFolderLabel by remember { mutableStateOf("Belum ada folder output") }
        var protectPassword by remember { mutableStateOf("") }
        var clearingCache by remember { mutableStateOf(false) }
        var signatureStrokes by remember { mutableStateOf<List<List<Offset>>>(emptyList()) }
        var annotationText by remember { mutableStateOf("") }
        val context = androidx.compose.ui.platform.LocalContext.current
        var language by remember { mutableStateOf(context.getSharedPreferences("pdf_machine_settings", MODE_PRIVATE).getString("language", "id") ?: "id") }
        val scope = rememberCoroutineScope()

        fun recordAction(label: String) {
            recentActions = (listOf(label + " • baru saja") + recentActions).take(30)
            context.getSharedPreferences("pdf_machine_history", MODE_PRIVATE)
                .edit().putString("items", recentActions.joinToString("\n")).apply()
        }
        LaunchedEffect(Unit) {
            recentActions = context.getSharedPreferences("pdf_machine_history", MODE_PRIVATE)
                .getString("items", "")?.lines()?.filter { it.isNotBlank() } ?: emptyList()
        }

        LaunchedEffect(Unit) {
            val prefs = context.getSharedPreferences("pdf_machine_settings", MODE_PRIVATE)
            outputFolderUri = prefs.getString("output_folder_uri", null)?.let(Uri::parse)
            outputFolderLabel = prefs.getString("output_folder_label", null) ?: "Belum ada folder output"
        }
        val outputFolderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) {
                try { contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION) } catch (_: Exception) { }
                outputFolderUri = uri
                outputFolderLabel = DocumentsContract.getTreeDocumentId(uri).substringAfterLast(":").ifBlank { "Folder output dipilih" }
                context.getSharedPreferences("pdf_machine_settings", MODE_PRIVATE).edit().putString("output_folder_uri", uri.toString()).putString("output_folder_label", outputFolderLabel).apply()
                status = "Folder output default berhasil dipilih."
            }
        }
        val pdfSavePicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { destination ->
            val sources = pendingImages
            pendingImages = emptyList()
            if (destination != null && sources.isNotEmpty()) scope.launch {
                status = try {
                    createPdfFromImages(sources, destination)
                    recordAction("Gambar ke PDF")
                    "PDF berhasil dibuat dan disimpan di lokasi yang kamu pilih."
                } catch (e: Exception) { "Gagal membuat PDF: " + (e.message ?: "kesalahan tidak diketahui") }
            } else if (destination == null) status = "Penyimpanan dibatalkan. Dokumen sumber tidak diubah."
        }
        val textSavePicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { destination ->
            if (destination != null) scope.launch {
                status = try {
                    val text = pendingExtractedText
                    withContext(Dispatchers.IO) {
                        contentResolver.openOutputStream(destination, "w")?.bufferedWriter(Charsets.UTF_8)?.use { it.write(text) }
                            ?: error("Lokasi penyimpanan tidak dapat dibuka")
                    }
                    recordAction("Ekstrak teks / OCR")
                    "Hasil ekstraksi teks berhasil disimpan di lokasi pilihanmu."
                } catch (e: Exception) { "Gagal menyimpan teks: " + (e.message ?: "kesalahan tidak diketahui") }
            } else status = "Penyimpanan dibatalkan."
        }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            selected = uri
            if (uri != null && activeTool != null) {
                stagedFiles = listOf(uri)
                outputDestination = null
                status = "File berhasil dipilih. Tentukan lokasi hasil, lalu jalankan proses."
            } else if (uri != null) { currentTab = "Dokumen" }
        }
        val wordInputPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                stagedFiles = listOf(uri)
                selected = uri
                outputDestination = null
                status = "Dokumen Word dipilih. Tentukan lokasi hasil, lalu jalankan proses."
            }
        }
        val pdfDestinationPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
            outputDestination = uri
            if (uri != null) status = "Lokasi penyimpanan hasil sudah dipilih."
        }
        val docxDestinationPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.wordprocessingml.document")) { uri ->
            outputDestination = uri
            if (uri != null) status = "Lokasi penyimpanan Word sudah dipilih."
        }
        val textDestinationPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
            outputDestination = uri
            if (uri != null) status = "Lokasi penyimpanan teks sudah dipilih."
        }
        val images = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { list ->
            if (list.isNotEmpty()) {
                pendingImages = list
                stagedFiles = list
                outputDestination = null
                status = "${list.size} gambar dipilih. Tentukan lokasi hasil, lalu jalankan proses."
            }
        }

        val operationSavePicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { destination ->
            outputDestination = destination
            if (destination != null) status = "Lokasi penyimpanan hasil sudah dipilih."
        }
        val mergePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { list ->
            if (list.size >= 2) {
                pendingMergeUris = list
                stagedFiles = list
                selected = list.first()
                outputDestination = null
                status = "${list.size} file PDF dipilih. Tentukan lokasi hasil, lalu jalankan proses."
            } else if (list.isNotEmpty()) status = "Pilih minimal dua file PDF untuk digabungkan."
        }
        val wordSavePicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.wordprocessingml.document")) { destination ->
            outputDestination = destination
            if (destination != null) status = "Lokasi penyimpanan Word sudah dipilih."
        }

        val tools = remember {
            listOf(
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
        }
        val filteredTools = tools

        suspend fun executeStagedProcess() {
            val tool = activeTool?.title ?: return
            val files = stagedFiles
            var destination = outputDestination
            if (files.isEmpty()) { status = "Pilih file terlebih dahulu."; return }
            if (destination == null && outputFolderUri != null) {
                val fileName = when (tool) {
                    "PDF ke Word" -> "hasil-konversi.docx"; "OCR offline" -> "hasil-ocr.txt"; "Word ke PDF" -> "word-ke-pdf.pdf"
                    "Edit & anotasi" -> "pdf-dengan-anotasi.pdf"; "Gabungkan PDF" -> "dokumen-gabungan.pdf"; "Pisahkan PDF" -> "halaman-terpisah.pdf"
                    "Kompres PDF" -> "pdf-terkompresi.pdf"; "Gambar ke PDF" -> "gambar-menjadi-pdf.pdf"; "Tanda tangan" -> "pdf-bertanda-tangan.pdf"
                    "Proteksi PDF" -> "pdf-terproteksi.pdf"; else -> "hasil.pdf"
                }
                val mime = if (tool == "PDF ke Word") "application/vnd.openxmlformats-officedocument.wordprocessingml.document" else if (tool == "OCR offline") "text/plain" else "application/pdf"
                destination = DocumentsContract.createDocument(contentResolver, outputFolderUri!!, mime, fileName)
            }
            if (destination == null) { status = "Pilih folder output atau lokasi penyimpanan hasil terlebih dahulu."; return }
            readingPdf = true
            status = "Memproses $tool secara lokal…"
            try {
                when (tool) {
                    "Gabungkan PDF" -> mergePdfs(files, destination)
                    "Pisahkan PDF" -> splitPdf(files.first(), selectedPages, destination)
                    "Kompres PDF" -> compressPdf(files.first(), destination, compressionQuality.toInt())
                    "PDF ke Word" -> convertPdfToDocx(files.first(), destination)
                    "Word ke PDF" -> convertDocxToPdf(files.first(), destination)
                    "Edit & anotasi" -> annotatePdf(files.first(), destination, annotationText, signatureStrokes, selectedPages)
                    "Gambar ke PDF" -> createPdfFromImages(files, destination)
                    "OCR offline" -> {
                        val result = extractTextOptimized(files.first()) { done, total, scanned ->
                            status = "OCR halaman $done/$total • $scanned halaman scan"
                        }
                        withContext(Dispatchers.IO) {
                            contentResolver.openOutputStream(destination, "w")?.bufferedWriter(Charsets.UTF_8)?.use { it.write(result.text) }
                                ?: error("Lokasi penyimpanan tidak dapat dibuka.")
                        }
                    }
                    "Tanda tangan" -> signPdf(files.first(), destination, signatureStrokes, selectedPages)
                    "Proteksi PDF" -> protectPdf(files.first(), destination, protectPassword)
                    else -> error("Fitur belum tersedia.")
                }
                recordAction(tool)
                if (tool == "Proteksi PDF") protectPassword = ""
                status = "$tool selesai. Hasil disimpan di lokasi pilihanmu."
                outputDestination = null
            } catch (e: Exception) {
                status = "Proses gagal: ${e.message ?: "kesalahan tidak diketahui"}"
            } finally { readingPdf = false }
        }

        fun beginExtraction() {
            val uri = selected ?: return
            if (!readingPdf) scope.launch {
                readingPdf = true
                status = "Membaca PDF di background…"
                try {
                    val result = extractTextOptimized(uri) { done, total, scanned ->
                        status = "Membaca halaman $done/$total • OCR pada $scanned halaman scan"
                    }
                    pendingExtractedText = result.text
                    status = if (result.fromCache) "Hasil dibuka dari cache • ${result.pageCount} halaman."
                        else "Selesai • ${result.pageCount} halaman • OCR ${result.scannedPages} halaman scan."
                    textSavePicker.launch("hasil-ekstraksi.txt")
                } catch (e: Exception) {
                    status = "Gagal membaca PDF: " + (e.message ?: "kesalahan")
                } finally { readingPdf = false }
            }
        }

        fun openViewer() {
            val uri = selected ?: return
            scope.launch {
                try {
                    val count = withContext(Dispatchers.IO) {
                        val input = contentResolver.openInputStream(uri) ?: error("PDF tidak dapat dibuka")
                        PDDocument.load(input, MemoryUsageSetting.setupTempFileOnly()).use { it.numberOfPages }
                    }
                    viewerPageCount = count
                    viewerPage = 0
                    showViewer = true
                } catch (e: Exception) { status = "Tidak dapat membuka pratinjau: ${e.message}" }
            }
        }

        LaunchedEffect(showViewer, viewerPage, selected) {
            val uri = selected
            if (showViewer && uri != null && viewerPageCount > 0) {
                viewerBitmap?.recycle()
                viewerBitmap = null
                try { viewerBitmap = withContext(Dispatchers.IO) { renderPdfPage(uri, viewerPage) } }
                catch (e: Exception) { status = "Gagal merender halaman: ${e.message}" }
            }
        }
        DisposableEffect(viewerBitmap) {
            onDispose { /* Bitmap diganti/didaur ulang saat halaman berubah atau dialog ditutup. */ }
        }

        val tileColors = listOf(
            Color(0xFF2563EB), Color(0xFF0D9488), Color(0xFF7C3AED), Color(0xFF2563A6),
            Color(0xFF0891B2), Color(0xFF16A34A), Color(0xFFCA8A04), Color(0xFFDB6B18),
            Color(0xFFDB2777), Color(0xFF475569)
        )

        Box(Modifier.fillMaxSize()) {
            Canvas(Modifier.matchParentSize()) {
                drawRect(Color(0xFFFFF9FD))
                drawCircle(
                    color = Color(0xFFB8A2E8).copy(alpha = 0.13f),
                    radius = size.minDimension * 0.58f,
                    center = Offset(size.width * 0.98f, size.height * 0.10f)
                )
                drawCircle(
                    color = Color(0xFF80CBC4).copy(alpha = 0.11f),
                    radius = size.minDimension * 0.48f,
                    center = Offset(size.width * 0.02f, size.height * 0.52f)
                )
                drawCircle(
                    color = Color(0xFFF2B6D2).copy(alpha = 0.10f),
                    radius = size.minDimension * 0.42f,
                    center = Offset(size.width * 0.94f, size.height * 0.91f)
                )
                drawCircle(
                    color = Color(0xFFB8A2E8).copy(alpha = 0.07f),
                    radius = size.minDimension * 0.22f,
                    center = Offset(size.width * 0.18f, size.height * 0.92f)
                )
            }
            Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFFF3EDF7)) {
                    listOf("Beranda", "Dokumen", "Riwayat", "Pengaturan").forEach { tab ->
                        val icon = when (tab) {
                            "Beranda" -> Icons.Default.Home
                            "Dokumen" -> Icons.Default.Folder
                            "Riwayat" -> Icons.Default.History
                            else -> Icons.Default.Settings
                        }
                        NavigationBarItem(
                            selected = currentTab == tab,
                            onClick = { currentTab = tab; activeTool = null },
                            icon = { Icon(icon, contentDescription = tab) },
                            label = { Text(tr(tab, language)) }
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("Offline PDF Machine", language), style = MaterialTheme.typography.headlineSmall)
                        Text(tr("Privasi lokal • file tetap dalam kendalimu", language), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Default.Shield, contentDescription = tr("Offline dan privat", language),
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.height(12.dp))

                when {
                    activeTool != null -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { activeTool = null }) { Icon(Icons.Default.ArrowBack, contentDescription = tr("Kembali", language)) }
                            Text(tr(activeTool!!.title, language), style = MaterialTheme.typography.titleLarge)
                        }
                        Text(tr(activeTool!!.subtitle, language), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(tr("Pengaturan proses", language), style = MaterialTheme.typography.titleMedium)
                                when (activeTool!!.title) {
                                    "Kompres PDF" -> {
                                        Text(tr("Kualitas hasil", language) + ": ${compressionQuality.toInt()}%")
                                        Slider(value = compressionQuality, onValueChange = { compressionQuality = it }, valueRange = 25f..100f)
                                        Text(tr("Kualitas rendah mengurangi resolusi dan ukuran file. Halaman dikonversi menjadi gambar; teks hasil tidak lagi dapat dipilih atau dicari.", language))
                                    }
                                    "Gambar ke PDF" -> {
                                        Text(tr("Kualitas gambar", language) + ": ${imageQuality.toInt()}%")
                                        Slider(value = imageQuality, onValueChange = { imageQuality = it }, valueRange = 20f..100f)
                                        Text(tr("Sumber gambar dipilih dari penyimpanan; file asli tidak diubah.", language))
                                    }
                                    "Pisahkan PDF" -> {
                                        Text(tr("Halaman yang akan diambil", language))
                                        OutlinedTextField(value = selectedPages, onValueChange = { selectedPages = it },
                                            modifier = Modifier.fillMaxWidth(), label = { Text(tr("Contoh: 1-3, 5, 8-10", language)) })
                                    }
                                    "Proteksi PDF" -> {
                                        OutlinedTextField(value = protectPassword, onValueChange = { protectPassword = it },
                                            modifier = Modifier.fillMaxWidth(), label = { Text(tr("Kata sandi untuk membuka PDF", language)) },
                                            supportingText = { Text(tr("Minimal 6 karakter. Diproses di perangkat.", language)) },
                                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), singleLine = true)
                                    }
                                    "Edit & anotasi" -> {
                                        OutlinedTextField(value = annotationText, onValueChange = { annotationText = it },
                                            modifier = Modifier.fillMaxWidth(), label = { Text(tr("Teks anotasi", language)) },
                                            placeholder = { Text(tr("Ketik catatan yang ingin ditambahkan ke PDF", language)) })
                                        Text(tr("Gambar anotasi atau sorotan di area berikut:", language))
                                        Canvas(Modifier.fillMaxWidth().height(130.dp).pointerInput(Unit) {
                                            detectDragGestures(
                                                onDragStart = { p -> signatureStrokes = signatureStrokes + listOf(listOf(Offset(p.x / size.width, p.y / size.height))) },
                                                onDrag = { c, _ -> c.consume(); val p = Offset(c.position.x / size.width, c.position.y / size.height); if (signatureStrokes.isNotEmpty()) signatureStrokes = signatureStrokes.dropLast(1) + listOf(signatureStrokes.last() + p) }
                                            )
                                        }) {
                                            drawRect(Color.White)
                                            signatureStrokes.forEach { stroke ->
                                                if (stroke.size > 1) {
                                                    val path = Path().apply { moveTo(stroke.first().x * size.width, stroke.first().y * size.height); stroke.drop(1).forEach { lineTo(it.x * size.width, it.y * size.height) } }
                                                    drawPath(path, Color(0xFFE53935), style = Stroke(width = 3.dp.toPx()))
                                                }
                                            }
                                        }
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                            TextButton(onClick = { signatureStrokes = emptyList(); annotationText = "" }) { Text(tr("Hapus anotasi", language)) }
                                        }
                                        OutlinedTextField(value = selectedPages, onValueChange = { selectedPages = it },
                                            modifier = Modifier.fillMaxWidth(), label = { Text(tr("Halaman anotasi (contoh: 1)", language)) })
                                    }
                                    "Tanda tangan" -> {
                                        Text(tr("Gambar tanda tangan di area berikut:", language))
                                        Canvas(
                                            Modifier.fillMaxWidth().height(130.dp)
                                                .pointerInput(Unit) {
                                                    detectDragGestures(
                                                        onDragStart = { point ->
                                                            val normalized = Offset(point.x / size.width, point.y / size.height)
                                                            signatureStrokes = signatureStrokes + listOf(listOf(normalized))
                                                        },
                                                        onDrag = { change, _ ->
                                                            change.consume()
                                                            val normalized = Offset(change.position.x / size.width, change.position.y / size.height)
                                                            if (signatureStrokes.isNotEmpty()) {
                                                                signatureStrokes = signatureStrokes.dropLast(1) + listOf(signatureStrokes.last() + normalized)
                                                            }
                                                        }
                                                    )
                                                }
                                        ) {
                                            drawRect(Color.White)
                                            signatureStrokes.forEach { stroke ->
                                                if (stroke.size > 1) {
                                                    val path = Path().apply {
                                                        moveTo(stroke.first().x * size.width, stroke.first().y * size.height)
                                                        stroke.drop(1).forEach { lineTo(it.x * size.width, it.y * size.height) }
                                                    }
                                                    drawPath(path, Color(0xFF123A72), style = Stroke(width = 3.dp.toPx()))
                                                } else if (stroke.isNotEmpty()) {
                                                    drawCircle(Color(0xFF123A72), 2.dp.toPx(),
                                                        Offset(stroke.first().x * size.width, stroke.first().y * size.height))
                                                }
                                            }
                                        }
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                            TextButton(onClick = { signatureStrokes = emptyList() }) { Text(tr("Hapus goresan", language)) }
                                        }
                                        OutlinedTextField(value = selectedPages, onValueChange = { selectedPages = it },
                                            modifier = Modifier.fillMaxWidth(), label = { Text(tr("Halaman tanda tangan (contoh: 1)", language)) })
                                    }
                                    else -> Text(tr("Pilih dokumen dan atur opsi sebelum menjalankan proses.", language))
                                }
                                Text(tr("File yang dipilih", language), style = MaterialTheme.typography.titleSmall)
                                if (stagedFiles.isEmpty()) {
                                    Text(tr("Belum ada file. Pilih file untuk memulai.", language), style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    stagedFiles.forEachIndexed { index, uri ->
                                        ListItem(
                                            headlineContent = { Text(getDisplayName(uri), maxLines = 2) },
                                            supportingContent = { Text(if (stagedFiles.size > 1) "${tr("File", language)} ${index + 1} ${tr("dari", language)} ${stagedFiles.size}" else tr("Siap diproses", language)) },
                                            leadingContent = { Icon(if (activeTool!!.title == "Gambar ke PDF") Icons.Default.Image else Icons.Default.InsertDriveFile, null) },
                                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                                        )
                                    }
                                }
                                Text("${tr("Hasil: ", language)}${outputDestination?.let { getDisplayName(it) } ?: tr("Belum memilih lokasi penyimpanan", language)}",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    FilledTonalIconButton(onClick = {
                                        when (activeTool!!.title) {
                                            "Gabungkan PDF" -> mergePicker.launch(arrayOf("application/pdf"))
                                            "Gambar ke PDF" -> images.launch(arrayOf("image/*"))
                                            "Word ke PDF" -> wordInputPicker.launch(arrayOf("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/msword", "application/x-msword"))
                                            else -> picker.launch(arrayOf("application/pdf"))
                                        }
                                    }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.FolderOpen, contentDescription = tr("Pilih file", language))
                                        Spacer(Modifier.width(6.dp)); Text(if (stagedFiles.isEmpty()) tr("Pilih file", language) else tr("Ganti file", language))
                                    }
                                    FilledTonalIconButton(onClick = {
                                        stagedFiles = emptyList()
                                        pendingMergeUris = emptyList()
                                        pendingImages = emptyList()
                                        selected = null
                                        outputDestination = null
                                        status = "Daftar file dan lokasi hasil dikosongkan."
                                    }, enabled = stagedFiles.isNotEmpty() || outputDestination != null) {
                                        Icon(Icons.Default.Delete, contentDescription = tr("Hapus file terpilih", language))
                                    }
                                    FilledTonalIconButton(onClick = {
                                        val name = when (activeTool!!.title) {
                                            "PDF ke Word" -> "hasil-konversi.docx"
                                            "Word ke PDF" -> "word-ke-pdf.pdf"
                                            "Edit & anotasi" -> "pdf-dengan-anotasi.pdf"
                                            "OCR offline" -> "hasil-ocr.txt"
                                            "Gambar ke PDF" -> "gambar-menjadi-pdf.pdf"
                                            "Gabungkan PDF" -> "dokumen-gabungan.pdf"
                                            "Pisahkan PDF" -> "halaman-terpisah.pdf"
                                            "Kompres PDF" -> "pdf-terkompresi.pdf"
                                            "Tanda tangan" -> "pdf-bertanda-tangan.pdf"
                                            "Proteksi PDF" -> "pdf-terproteksi.pdf"
                                            else -> "hasil.pdf"
                                        }
                                        when (activeTool!!.title) {
                                            "PDF ke Word" -> docxDestinationPicker.launch(name)
                                            "OCR offline" -> textDestinationPicker.launch(name)
                                            else -> pdfDestinationPicker.launch(name)
                                        }
                                    }, enabled = stagedFiles.isNotEmpty()) {
                                        Icon(Icons.Default.SaveAs, contentDescription = tr("Pilih lokasi penyimpanan", language))
                                    }
                                    FilledIconButton(onClick = { scope.launch { executeStagedProcess() } },
                                        enabled = !readingPdf && stagedFiles.isNotEmpty() && (outputDestination != null || outputFolderUri != null) &&
                                            (activeTool!!.title != "Tanda tangan" || signatureStrokes.isNotEmpty()) &&
                                            (activeTool!!.title != "Proteksi PDF" || protectPassword.length >= 6) &&
                                            (activeTool!!.title != "Edit & anotasi" || annotationText.isNotBlank() || signatureStrokes.isNotEmpty())) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = tr("Jalankan proses", language))
                                    }
                                }
                                Text(tr("Urutan: pilih file → pilih lokasi hasil → jalankan. File asli tidak diubah.", language),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(tr("Catatan: hanya fitur yang sudah tersedia yang akan mengeksekusi proses. Fitur lain tidak akan mengubah file sumber.", language), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    currentTab == "Beranda" -> {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(tr("Semua alat", language), style = MaterialTheme.typography.titleLarge)
                            FilledTonalButton(onClick = { outputFolderPicker.launch(outputFolderUri) }) {
                                Icon(Icons.Default.Folder, contentDescription = tr("Pilih folder output", language))
                                Spacer(Modifier.width(6.dp)); Text(tr("Folder output", language))
                            }
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.FolderOpen, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp), contentDescription = null)
                            Spacer(Modifier.width(6.dp)); Text(outputFolderLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        Spacer(Modifier.height(8.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filteredTools) { tool ->
                                val index = tools.indexOf(tool)
                                ExplodingToolCard(tool, tileColors[index], tool.title in setOf("Gabungkan PDF", "Pisahkan PDF", "Kompres PDF", "PDF ke Word", "Word ke PDF", "Proteksi PDF", "Gambar ke PDF", "OCR offline", "Edit & anotasi", "Tanda tangan"), language) {
                                    activeTool = tool
                                    stagedFiles = emptyList()
                                    pendingMergeUris = emptyList()
                                    pendingImages = emptyList()
                                    selected = null
                                    outputDestination = null
                                    signatureStrokes = emptyList()
                                }
                            }
                        }
                    }

                    currentTab == "Dokumen" -> {
                        Text(tr("Dokumen", language), style = MaterialTheme.typography.headlineSmall)
                        Text(tr("Pilih PDF dari penyimpanan perangkat. Tidak ada vault tersembunyi atau unggahan.", language), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(14.dp))
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.PictureAsPdf, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                                Text(if (selected == null) tr("Belum ada dokumen aktif", language) else tr("Satu dokumen PDF dipilih",
                                    style = MaterialTheme.typography.titleMedium)
                                OutlinedButton(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) {
                                    Text(tr("Pilih dokumen dari perangkat", language))
                                }
                                if (selected != null) {
                                    Button(onClick = { openViewer() }, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Default.Visibility, null); Spacer(Modifier.width(8.dp)); Text(tr("Baca PDF", language))
                                    }
                                    OutlinedButton(onClick = { beginExtraction() }, modifier = Modifier.fillMaxWidth(), enabled = !readingPdf) {
                                        Text(tr("Ekstrak teks / OCR", language))
                                    }
                                    OutlinedButton(onClick = {
                                        scope.launch { try { status = readInfo(selected!!) } catch (e: Exception) { status = "Gagal: ${e.message}" } }
                                    }, modifier = Modifier.fillMaxWidth()) { Text(tr("Informasi dokumen", language)) }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(tr("Lokasi penyimpanan hasil selalu dipilih melalui pemilih file Android saat ekspor.", language), style = MaterialTheme.typography.bodySmall)
                    }

                    currentTab == "Riwayat" -> {
                        Text(tr("Riwayat aktivitas", language), style = MaterialTheme.typography.headlineSmall)
                        Text(tr("Riwayat lokal di perangkat ini.", language), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        if (recentActions.isEmpty()) {
                            Card(Modifier.fillMaxWidth()) { Text(tr("Belum ada aktivitas.", language), Modifier.padding(16.dp)) }
                        } else {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = {
                                    recentActions = emptyList()
                                    context.getSharedPreferences("pdf_machine_history", MODE_PRIVATE).edit().remove("items").apply()
                                }) { Text(tr("Hapus riwayat", language)) }
                            }
                            recentActions.forEach { item ->
                                ListItem(
                                    headlineContent = { Text(item.substringBefore(" •")) },
                                    supportingContent = { Text(item.substringAfter(" •", "Aktivitas lokal")) },
                                    leadingContent = { Icon(Icons.Default.History, null) }
                                )
                                HorizontalDivider()
                            }
                        }
                    }

                    else -> {
                        Text(tr("Pengaturan", language), style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(12.dp))
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Security, null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(tr("Privasi dokumen", language), style = MaterialTheme.typography.titleMedium)
                                        Text(tr("Pemrosesan berlangsung di perangkat; tidak ada unggahan otomatis.", language), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                HorizontalDivider()
                                Text(tr("Bahasa antarmuka", language), style = MaterialTheme.typography.titleMedium)
                                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                                    listOf("id" to "Indonesia", "en" to "English", "es" to "Español").forEachIndexed { index, item ->
                                        SegmentedButton(selected = language == item.first, onClick = { language = item.first; context.getSharedPreferences("pdf_machine_settings", MODE_PRIVATE).edit().putString("language", item.first).apply() }, shape = SegmentedButtonDefaults.itemShape(index, 3)) { Text(item.second) }
                                    }
                                }
                                Text(tr("Kualitas kompresi default: ", language) + "${compressionQuality.toInt()}%")
                                Slider(value = compressionQuality, onValueChange = { compressionQuality = it }, valueRange = 25f..100f)
                                Text(tr("Kualitas gambar default: ", language) + "${imageQuality.toInt()}%")
                                Slider(value = imageQuality, onValueChange = { imageQuality = it }, valueRange = 20f..100f)
                                HorizontalDivider()
                                Text(tr("Penyimpanan", language), style = MaterialTheme.typography.titleMedium)
                                Text(tr("Aplikasi tidak membuat Document Vault. Kamu memilih sendiri lokasi setiap hasil ekspor.", language))
                                Text(tr("Cache teks sementara disimpan di cache privat aplikasi dan dapat dihapus oleh sistem.", language))
                                OutlinedButton(onClick = {
                                    if (!clearingCache) scope.launch {
                                        clearingCache = true
                                        status = "Sedang membersihkan cache ekstraksi…"
                                        try {
                                            val empty = withContext(Dispatchers.IO) {
                                                val dir = cacheDir.resolve("pdf-text-cache")
                                                dir.deleteRecursively()
                                                !dir.exists() || dir.listFiles()?.isEmpty() == true
                                            }
                                            status = if (empty) "Cache ekstraksi berhasil dibersihkan dan diverifikasi kosong." else "Masih ada item cache yang belum terhapus."
                                        } catch (e: Exception) { status = "Gagal membersihkan cache: ${e.message ?: "kesalahan tidak diketahui"}" }
                                        finally { clearingCache = false }
                                    }
                                }, modifier = Modifier.fillMaxWidth(), enabled = !clearingCache) {
                                    if (clearingCache) { CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp); Spacer(Modifier.width(8.dp)); Text(tr("Membersihkan cache…", language)) }
                                    else Text(tr("Bersihkan cache ekstraksi", language))
                                }
                                Text("${tr("Status cache: ", language)}${tr(if (clearingCache) "sedang dibersihkan" else if (cacheDir.resolve("pdf-text-cache").listFiles().isNullOrEmpty()) "kosong" else "berisi data", language)}", style = MaterialTheme.typography.bodySmall)
                                Text(tr("Versi 0.3.0 • Offline PDF Machine", language), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                if ((currentTab != "Beranda" || activeTool != null) && status.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Card(Modifier.fillMaxWidth()) {
                        Text(translateStatus(status, language), Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            }
        }

        if (showViewer) {
            AlertDialog(
                onDismissRequest = {
                    showViewer = false
                    viewerBitmap?.recycle()
                    viewerBitmap = null
                },
                title = { Text(tr("Pembaca PDF", language)) },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${tr("Halaman ", language)}${viewerPage + 1}${tr(" dari ", language)}$viewerPageCount")
                        Spacer(Modifier.height(8.dp))
                        val bmp = viewerBitmap
                        if (bmp != null && !bmp.isRecycled) {
                            androidx.compose.foundation.Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Pratinjau halaman PDF",
                                modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp),
                                contentScale = androidx.compose.ui.layout.ContentScale.Fit
                            )
                        } else {
                            Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (viewerPage > 0) viewerPage-- }, enabled = viewerPage > 0) {
                                Icon(Icons.Default.ChevronLeft, "Halaman sebelumnya")
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { if (viewerPage < viewerPageCount - 1) viewerPage++ }, enabled = viewerPage < viewerPageCount - 1) {
                                Icon(Icons.Default.ChevronRight, "Halaman berikutnya")
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = {
                    showViewer = false
                    viewerBitmap?.recycle()
                    viewerBitmap = null
                }) { Text(tr("Tutup", language)) } }
            )
        }
    }




    private data class WordRun(val text: String, val bold: Boolean, val italic: Boolean, val underline: Boolean, val sizePt: Float, val color: Int, val fontFamily: String = "sans-serif")
    private data class WordInlineImage(val bitmap: Bitmap, val widthPt: Float, val heightPt: Float)
    private data class WordParagraph(val runs: List<WordRun>, val alignment: Layout.Alignment, val beforePt: Float, val afterPt: Float, val lineSpacing: Float, val leftIndentPt: Float, val firstIndentPt: Float, val images: List<WordInlineImage> = emptyList(), val pageBreakBefore: Boolean = false)

    private suspend fun convertDocxToPdf(uri: Uri, destination: Uri) = withContext(Dispatchers.IO) {
        val fileName = getDisplayName(uri).lowercase()
        val isLegacyDoc = fileName.endsWith(".doc") && !fileName.endsWith(".docx")
        val paragraphs: List<WordParagraph>
        var pageWidth = 612f
        var pageHeight = 792f
        var marginLeft = 72f
        var marginRight = 72f
        var marginTop = 72f
        var marginBottom = 72f
        if (isLegacyDoc) {
            val stream = contentResolver.openInputStream(uri) ?: error("Dokumen Word tidak dapat dibuka.")
            val text = stream.use { input -> HWPFDocument(input).use { doc -> WordExtractor(doc).use { it.text } } }
            paragraphs = text.replace("\r", "").split("\n").filter { it.isNotBlank() }.map {
                WordParagraph(listOf(WordRun(it, false, false, false, 11f, android.graphics.Color.BLACK, "serif")),
                    Layout.Alignment.ALIGN_NORMAL, 0f, 6f, 1.0f, 0f, 0f)
            }
        } else {
            val entries = HashMap<String, ByteArray>()
            ZipInputStream(contentResolver.openInputStream(uri) ?: error("Dokumen Word tidak dapat dibuka.")).use { zip ->
                while (true) { val entry = zip.nextEntry ?: break; if (!entry.isDirectory) entries[entry.name] = zip.readBytes() }
            }
            val rawBytes = entries["word/document.xml"] ?: error("File DOCX tidak valid atau tidak memiliki document.xml.")
            val raw = rawBytes.toString(Charsets.UTF_8)
            val section = Regex("<w:sectPr\\b[^>]*>(.*?)</w:sectPr>", RegexOption.DOT_MATCHES_ALL).find(raw)?.value.orEmpty()
            Regex("<w:pgSz\\b[^>]*/>").find(section)?.value?.let { tag ->
                Regex("w:w=\"(\\d+)\"").find(tag)?.groupValues?.get(1)?.toFloatOrNull()?.let { pageWidth = it / 20f }
                Regex("w:h=\"(\\d+)\"").find(tag)?.groupValues?.get(1)?.toFloatOrNull()?.let { pageHeight = it / 20f }
                if (Regex("w:orient=\"landscape\"").containsMatchIn(tag) && pageWidth < pageHeight) { val t = pageWidth; pageWidth = pageHeight; pageHeight = t }
            }
            Regex("<w:pgMar\\b[^>]*/>").find(section)?.value?.let { tag ->
                fun margin(name: String, fallback: Float) = Regex("w:$name=\"(\\d+)\"").find(tag)?.groupValues?.get(1)?.toFloatOrNull()?.div(20f) ?: fallback
                marginLeft = margin("left", marginLeft); marginRight = margin("right", marginRight)
                marginTop = margin("top", marginTop); marginBottom = margin("bottom", marginBottom)
            }
            val relsRaw = entries["word/_rels/document.xml.rels"]?.toString(Charsets.UTF_8).orEmpty()
            val imageTargets = Regex("<Relationship\\b[^>]*Id=\"([^\"]+)\"[^>]*Target=\"([^\"]+)\"").findAll(relsRaw).associate { it.groupValues[1] to it.groupValues[2] }
            val pTags = Regex("<w:p\\b[^>]*>.*?</w:p>", RegexOption.DOT_MATCHES_ALL).findAll(raw).map { it.value }.toList()
            paragraphs = pTags.mapNotNull { p ->
                val pPr = Regex("<w:pPr\\b[^>]*>(.*?)</w:pPr>", RegexOption.DOT_MATCHES_ALL).find(p)?.groupValues?.get(1).orEmpty()
                val alignment = when (Regex("<w:jc\\b[^>]*w:val=\"([^\"]+)\"").find(pPr)?.groupValues?.get(1)) {
                    "center" -> Layout.Alignment.ALIGN_CENTER
                    "right" -> Layout.Alignment.ALIGN_OPPOSITE
                    "both", "distribute" -> Layout.Alignment.ALIGN_NORMAL
                    else -> Layout.Alignment.ALIGN_NORMAL
                }
                fun pTwips(tag: String, attr: String): Float = Regex("<w:$tag\\b[^>]*w:$attr=\"(-?\\d+)\"").find(pPr)?.groupValues?.get(1)?.toFloatOrNull()?.div(20f) ?: 0f
                val spacingTag = Regex("<w:spacing\\b[^>]*/>").find(pPr)?.value.orEmpty()
                val before = Regex("w:before=\"(\\d+)\"").find(spacingTag)?.groupValues?.get(1)?.toFloatOrNull()?.div(20f) ?: 0f
                val after = Regex("w:after=\"(\\d+)\"").find(spacingTag)?.groupValues?.get(1)?.toFloatOrNull()?.div(20f) ?: 6f
                val line = Regex("w:line=\"(\\d+)\"").find(spacingTag)?.groupValues?.get(1)?.toFloatOrNull()?.let { if (it > 100f) it / 240f else 1f } ?: 1f
                val indent = Regex("<w:ind\\b[^>]*/>").find(pPr)?.value.orEmpty()
                val left = Regex("w:left=\"(\\d+)\"").find(indent)?.groupValues?.get(1)?.toFloatOrNull()?.div(20f) ?: 0f
                val first = Regex("w:firstLine=\"(\\d+)\"").find(indent)?.groupValues?.get(1)?.toFloatOrNull()?.div(20f) ?: 0f
                val runs = mutableListOf<WordRun>()
                Regex("<w:r\\b[^>]*>.*?</w:r>", RegexOption.DOT_MATCHES_ALL).findAll(p).forEach { match ->
                    val run = match.value
                    val text = Regex("<w:t\\b[^>]*>(.*?)</w:t>|<w:delText\\b[^>]*>(.*?)</w:delText>", RegexOption.DOT_MATCHES_ALL).findAll(run)
                        .joinToString("") { it.groupValues[1].ifEmpty { it.groupValues[2] } }
                        .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'")
                    if (text.isNotEmpty()) {
                        val rPr = Regex("<w:rPr\\b[^>]*>(.*?)</w:rPr>", RegexOption.DOT_MATCHES_ALL).find(run)?.groupValues?.get(1).orEmpty()
                        val bold = Regex("<w:b(?:\\s|/|>)").containsMatchIn(rPr) && !Regex("<w:b\\b[^>]*w:val=\"0\"").containsMatchIn(rPr)
                        val italic = Regex("<w:i(?:\\s|/|>)").containsMatchIn(rPr) && !Regex("<w:i\\b[^>]*w:val=\"0\"").containsMatchIn(rPr)
                        val underline = Regex("<w:u\\b[^>]*w:val=\"(?!none)[^\"]+\"").containsMatchIn(rPr) || Regex("<w:u\\s*/>").containsMatchIn(rPr)
                        val size = Regex("<w:sz\\b[^>]*w:val=\"(\\d+)\"").find(rPr)?.groupValues?.get(1)?.toFloatOrNull()?.div(2f) ?: 11f
                        val hex = Regex("<w:color\\b[^>]*w:val=\"([0-9A-Fa-f]{6})\"").find(rPr)?.groupValues?.get(1)
                        val color = hex?.toLongOrNull(16)?.toInt()?.let { android.graphics.Color.rgb((it shr 16) and 255, (it shr 8) and 255, it and 255) } ?: android.graphics.Color.BLACK
                        val font = Regex("<w:rFonts\\b[^>]*w:ascii=\"([^\"]+)\"").find(rPr)?.groupValues?.get(1) ?: "sans-serif"
                        runs.add(WordRun(text, bold, italic, underline, size, color, font))
                    }
                }
                val inlineImages = Regex("<a:blip\\b[^>]*r:embed=\"([^\"]+)\"").findAll(p).mapNotNull { match ->
                    val target = imageTargets[match.groupValues[1]] ?: return@mapNotNull null
                    val normalized = if (target.startsWith("/")) target.removePrefix("/") else "word/" + target.removePrefix("./")
                    val bytes = entries[normalized] ?: entries["word/" + target.substringAfterLast("/")] ?: return@mapNotNull null
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@mapNotNull null
                    val extent = Regex("<wp:extent\\b[^>]*cx=\"(\\d+)\"[^>]*cy=\"(\\d+)\"").find(p)
                    val w = extent?.groupValues?.get(1)?.toFloatOrNull()?.div(12700f) ?: 240f
                    val h = extent?.groupValues?.get(2)?.toFloatOrNull()?.div(12700f) ?: (w * bitmap.height / bitmap.width)
                    WordInlineImage(bitmap, w, h)
                }.toList()
                if (runs.isEmpty() && inlineImages.isEmpty()) null else WordParagraph(runs, alignment, before, after, line, left, first, inlineImages, Regex("<w:pageBreakBefore\\b").containsMatchIn(pPr) || Regex("<w:br\\b[^>]*w:type=\"page\"").containsMatchIn(p))
            }
            require(entries.containsKey("word/document.xml")) { "DOCX tidak valid." }
        }
        require(paragraphs.isNotEmpty()) { "Dokumen Word tidak berisi teks yang dapat dikonversi." }
        val pdf = PdfDocument()
        try {
            val width = pageWidth.toInt().coerceIn(200, 2000)
            val height = pageHeight.toInt().coerceIn(200, 3000)
            val contentWidth = (width - marginLeft - marginRight).toInt().coerceAtLeast(80)
            var pageNumber = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(width, height, pageNumber).create())
            var canvas = page.canvas
            var y = marginTop
            fun newPage() {
                pdf.finishPage(page); pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(width, height, pageNumber).create())
                canvas = page.canvas; y = marginTop
            }
            paragraphs.forEach { paragraph ->
                y += paragraph.beforePt
                val builder = SpannableStringBuilder()
                paragraph.runs.forEach { run ->
                    val start = builder.length
                    builder.append(run.text)
                    val end = builder.length
                    if (run.bold || run.italic) builder.setSpan(StyleSpan((if (run.bold) Typeface.BOLD else 0) or (if (run.italic) Typeface.ITALIC else 0)), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    if (run.underline) builder.setSpan(UnderlineSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    builder.setSpan(AbsoluteSizeSpan(run.sizePt.toInt().coerceAtLeast(5), true), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    builder.setSpan(ForegroundColorSpan(run.color), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    builder.setSpan(TypefaceSpan(run.fontFamily), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                val paint = TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.BLACK; textSize = 11f; typeface = Typeface.create("sans-serif", Typeface.NORMAL) }
                val indent = (paragraph.leftIndentPt + paragraph.firstIndentPt).toInt().coerceAtLeast(0)
                val layoutWidth = (contentWidth - indent).coerceAtLeast(40)
                if (paragraph.pageBreakBefore && y > marginTop) newPage()
                if (builder.isNotEmpty() && paragraph.firstIndentPt != 0f) builder.setSpan(LeadingMarginSpan.Standard(paragraph.firstIndentPt.toInt(), 0), 0, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                val layout = if (builder.isNotEmpty()) StaticLayout.Builder.obtain(builder, 0, builder.length, paint, layoutWidth)
                    .setAlignment(paragraph.alignment).setIncludePad(false)
                    .setLineSpacing(0f, paragraph.lineSpacing.coerceIn(0.7f, 3f)).build() else null
                val imageHeight = paragraph.images.sumOf { (it.heightPt * (contentWidth / it.widthPt).coerceAtMost(1f)).toDouble() }.toFloat()
                val textHeight = layout?.height?.toFloat() ?: 0f
                if (y + textHeight + imageHeight > height - marginBottom && y > marginTop) newPage()
                if (layout != null) {
                    canvas.save()
                    canvas.translate(marginLeft + paragraph.leftIndentPt, y)
                    layout.draw(canvas)
                    canvas.restore()
                    y += textHeight
                }
                paragraph.images.forEach { image ->
                    val scale = (contentWidth / image.widthPt).coerceAtMost(1f)
                    val drawWidth = image.widthPt * scale
                    val drawHeight = image.heightPt * scale
                    if (y + drawHeight > height - marginBottom && y > marginTop) newPage()
                    val destinationRect = android.graphics.RectF(marginLeft, y, marginLeft + drawWidth, y + drawHeight)
                    canvas.drawBitmap(image.bitmap, null, destinationRect, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG))
                    y += drawHeight + 4f
                }
                y += paragraph.afterPt
            }
            pdf.finishPage(page)
            contentResolver.openOutputStream(destination, "w")?.use { pdf.writeTo(it) } ?: error("Lokasi PDF tidak dapat dibuka.")
        } finally { pdf.close() }
        paragraphs.flatMap { it.images }.forEach { image -> image.bitmap.recycle() }
    }

    private suspend fun annotatePdf(uri: Uri, destination: Uri, note: String, strokes: List<List<Offset>>, pageSpec: String) = withContext(Dispatchers.IO) {
        require(note.isNotBlank() || strokes.isNotEmpty()) { "Tambahkan teks atau gambar anotasi." }
        val input = contentResolver.openInputStream(uri) ?: error("PDF tidak dapat dibuka.")
        PDDocument.load(input, MemoryUsageSetting.setupTempFileOnly()).use { document ->
            val page = document.getPage(parsePageRanges(pageSpec, document.numberOfPages).first())
            if (note.isNotBlank()) PDPageContentStream(document, page, AppendMode.APPEND, true, true).use { c ->
                c.beginText(); c.setFont(PDType1Font.HELVETICA, 12f); c.setNonStrokingColor(190, 35, 35); c.newLineAtOffset(48f, page.mediaBox.height - 54f); c.showText(note.take(180).replace(Regex("[^\\x20-\\x7E]"), "?")); c.endText()
            }
            if (strokes.isNotEmpty()) {
                val bitmap = Bitmap.createBitmap(1200, 360, Bitmap.Config.ARGB_8888)
                try {
                    val canvas = android.graphics.Canvas(bitmap)
                    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(220, 35, 45); style = android.graphics.Paint.Style.STROKE; strokeWidth = 8f; strokeCap = android.graphics.Paint.Cap.ROUND; strokeJoin = android.graphics.Paint.Join.ROUND }
                    strokes.forEach { stroke -> if (stroke.size > 1) { val p = android.graphics.Path(); p.moveTo(stroke.first().x * bitmap.width, stroke.first().y * bitmap.height); stroke.drop(1).forEach { p.lineTo(it.x * bitmap.width, it.y * bitmap.height) }; canvas.drawPath(p, paint) } }
                    val bytes = java.io.ByteArrayOutputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out); out.toByteArray() }
                    val image = PDImageXObject.createFromByteArray(document, bytes, "annotation"); val w = page.mediaBox.width * 0.62f
                    PDPageContentStream(document, page, AppendMode.APPEND, true, true).use { it.drawImage(image, 35f, 35f, w, w * 0.30f) }
                } finally { bitmap.recycle() }
            }
            contentResolver.openOutputStream(destination, "w")?.use { document.save(it) } ?: error("Lokasi hasil tidak dapat dibuka.")
        }
    }

    private fun getDisplayName(uri: Uri): String {
        var name: String? = null
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) { val i = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME); if (i >= 0) name = cursor.getString(i) }
        }
        return name?.takeIf { it.isNotBlank() } ?: (uri.lastPathSegment ?: "Dokumen tanpa nama")
    }

    private fun escapeXml(value: String): String = value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;")

    private suspend fun convertPdfToDocx(uri: Uri, destination: Uri) = withContext(Dispatchers.IO) {
        val extracted = extractTextOptimized(uri) { _, _, _ -> }.text
        require(extracted.isNotBlank()) { "Tidak ditemukan teks yang dapat dikonversi pada PDF ini." }
        val paragraphs = extracted.replace("\r", "").split("\n").joinToString("") { line -> "<w:p><w:r><w:t xml:space=\"preserve\">${escapeXml(line)}</w:t></w:r></w:p>" }
        val output = contentResolver.openOutputStream(destination, "w") ?: error("Lokasi DOCX tidak dapat dibuka.")
        ZipOutputStream(output).use { zip ->
            fun add(name: String, data: String) { zip.putNextEntry(ZipEntry(name)); zip.write(data.toByteArray(Charsets.UTF_8)); zip.closeEntry() }
            add("[Content_Types].xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>")
            add("_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/></Relationships>")
            add("word/document.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>$paragraphs<w:sectPr/></w:body></w:document>")
        }
    }

    private suspend fun protectPdf(uri: Uri, destination: Uri, password: String) = withContext(Dispatchers.IO) {
        require(password.length >= 6) { "Kata sandi minimal 6 karakter." }
        val input = contentResolver.openInputStream(uri) ?: error("PDF tidak dapat dibuka.")
        PDDocument.load(input, MemoryUsageSetting.setupTempFileOnly()).use { document ->
            val policy = StandardProtectionPolicy(UUID.randomUUID().toString(), password, AccessPermission())
            policy.encryptionKeyLength = 128
            policy.permissions = AccessPermission()
            document.protect(policy)
            val output = contentResolver.openOutputStream(destination, "w") ?: error("Lokasi penyimpanan tidak dapat dibuka.")
            output.use { document.save(it) }
        }
    }

    private suspend fun mergePdfs(uris: List<Uri>, destination: Uri) = withContext(Dispatchers.IO) {
        require(uris.size >= 2) { "Pilih minimal dua PDF." }
        PDDocument().use { merged ->
            uris.forEach { uri ->
                kotlinx.coroutines.currentCoroutineContext().ensureActive()
                val input = contentResolver.openInputStream(uri) ?: error("Salah satu PDF tidak dapat dibuka.")
                PDDocument.load(input, MemoryUsageSetting.setupTempFileOnly()).use { source ->
                    for (index in 0 until source.numberOfPages) merged.importPage(source.getPage(index))
                }
            }
            require(merged.numberOfPages > 0) { "Tidak ada halaman untuk digabungkan." }
            val output = contentResolver.openOutputStream(destination, "w") ?: error("Tujuan penyimpanan tidak dapat dibuka.")
            output.use { merged.save(it) }
        }
    }

    private fun parsePageRanges(specification: String, pageCount: Int): List<Int> {
        val result = linkedSetOf<Int>()
        specification.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { token ->
            val parts = token.split("-").map { it.trim() }
            require(parts.size <= 2) { "Format rentang halaman tidak valid: $token" }
            val first = parts[0].toIntOrNull() ?: error("Nomor halaman tidak valid: $token")
            val last = if (parts.size == 1) first else if (parts[1].isBlank()) pageCount else parts[1].toIntOrNull()
                ?: error("Nomor halaman akhir tidak valid: $token")
            require(first >= 1 && last >= first && last <= pageCount) { "Rentang $token di luar jumlah halaman PDF (1-$pageCount)." }
            for (page in first..last) result.add(page - 1)
        }
        require(result.isNotEmpty()) { "Masukkan halaman, misalnya 1-3, 5." }
        return result.toList()
    }

    private suspend fun splitPdf(uri: Uri, ranges: String, destination: Uri) = withContext(Dispatchers.IO) {
        val input = contentResolver.openInputStream(uri) ?: error("PDF tidak dapat dibuka.")
        PDDocument.load(input, MemoryUsageSetting.setupTempFileOnly()).use { source ->
            val pages = parsePageRanges(ranges, source.numberOfPages)
            PDDocument().use { outputDocument ->
                pages.forEach { outputDocument.importPage(source.getPage(it)) }
                val output = contentResolver.openOutputStream(destination, "w") ?: error("Tujuan penyimpanan tidak dapat dibuka.")
                output.use { outputDocument.save(it) }
            }
        }
    }

    private suspend fun compressPdf(uri: Uri, destination: Uri, quality: Int) = withContext(Dispatchers.IO) {
        require(quality in 25..100) { "Kualitas harus antara 25% dan 100%." }
        val descriptor: ParcelFileDescriptor = contentResolver.openFileDescriptor(uri, "r")
            ?: error("PDF tidak dapat dirender.")
        val renderer: PdfRenderer = PdfRenderer(descriptor)
        val pdf = PdfDocument()
        try {
            for (index in 0 until renderer.pageCount) {
                kotlinx.coroutines.currentCoroutineContext().ensureActive()
                val sourcePage = renderer.openPage(index)
                try {
                    val maxDimension = (650 + quality * 15).coerceIn(1000, 2150)
                    val scale = maxDimension.toFloat() / maxOf(sourcePage.width, sourcePage.height).toFloat()
                    val bitmap = Bitmap.createBitmap(
                        (sourcePage.width * scale).toInt().coerceAtLeast(1),
                        (sourcePage.height * scale).toInt().coerceAtLeast(1),
                        Bitmap.Config.ARGB_8888
                    )
                    try {
                        sourcePage.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val jpeg = java.io.ByteArrayOutputStream()
                        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, jpeg)
                        val compressed = android.graphics.BitmapFactory.decodeByteArray(jpeg.toByteArray(), 0, jpeg.size())
                            ?: error("Gagal mengompres halaman ${index + 1}.")
                        try {
                            val info = PdfDocument.PageInfo.Builder(compressed.width, compressed.height, index + 1).create()
                            val page = pdf.startPage(info)
                            page.canvas.drawBitmap(compressed, 0f, 0f, null)
                            pdf.finishPage(page)
                        } finally {
                            compressed.recycle()
                        }
                    } finally {
                        bitmap.recycle()
                    }
                } finally {
                    sourcePage.close()
                }
            }
            val output = contentResolver.openOutputStream(destination, "w")
                ?: error("Tujuan penyimpanan tidak dapat dibuka.")
            output.use { pdf.writeTo(it) }
        } finally {
            pdf.close()
            renderer.close()
            descriptor.close()
        }
    }

    private suspend fun signPdf(uri: Uri, destination: Uri, strokes: List<List<Offset>>, pageSpecification: String) =
        withContext(Dispatchers.IO) {
            require(strokes.isNotEmpty()) { "Gambar tanda tangan terlebih dahulu." }
            val input = contentResolver.openInputStream(uri) ?: error("PDF tidak dapat dibuka.")
            PDDocument.load(input, MemoryUsageSetting.setupTempFileOnly()).use { document ->
                val targetPage = parsePageRanges(pageSpecification, document.numberOfPages).first()
                val bitmap = Bitmap.createBitmap(1200, 360, Bitmap.Config.ARGB_8888)
                try {
                    val canvas = android.graphics.Canvas(bitmap)
                    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.rgb(18, 58, 114)
                        style = android.graphics.Paint.Style.STROKE
                        strokeWidth = 8f
                        strokeCap = android.graphics.Paint.Cap.ROUND
                        strokeJoin = android.graphics.Paint.Join.ROUND
                    }
                    strokes.forEach { stroke ->
                        if (stroke.size == 1) {
                            canvas.drawCircle(stroke.first().x * bitmap.width, stroke.first().y * bitmap.height, 5f, paint)
                        } else if (stroke.size > 1) {
                            val path = android.graphics.Path()
                            path.moveTo(stroke.first().x * bitmap.width, stroke.first().y * bitmap.height)
                            stroke.drop(1).forEach { path.lineTo(it.x * bitmap.width, it.y * bitmap.height) }
                            canvas.drawPath(path, paint)
                        }
                    }
                    val bytes = java.io.ByteArrayOutputStream().use { stream ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                        stream.toByteArray()
                    }
                    val image = PDImageXObject.createFromByteArray(document, bytes, "signature")
                    val page = document.getPage(targetPage)
                    val box = page.mediaBox
                    val width = (box.width * 0.38f).coerceAtMost(220f)
                    PDPageContentStream(document, page, AppendMode.APPEND, true, true).use { content ->
                        content.drawImage(image, 48f, 48f, width, width * 0.30f)
                    }
                } finally { bitmap.recycle() }
                val output = contentResolver.openOutputStream(destination, "w") ?: error("Tujuan penyimpanan tidak dapat dibuka.")
                output.use { document.save(it) }
            }
        }

    private suspend fun renderPdfPage(uri: Uri, pageIndex: Int): Bitmap {
        val descriptor = contentResolver.openFileDescriptor(uri, "r") ?: error("File PDF tidak mendukung pembacaan acak")
        descriptor.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val page = renderer.openPage(pageIndex)
                try {
                    val scale = (1800f / maxOf(page.width, page.height).toFloat()).coerceAtMost(2f)
                    val bitmap = Bitmap.createBitmap(
                        (page.width * scale).toInt().coerceAtLeast(1),
                        (page.height * scale).toInt().coerceAtLeast(1),
                        Bitmap.Config.ARGB_8888
                    )
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    return bitmap
                } finally { page.close() }
            }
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
