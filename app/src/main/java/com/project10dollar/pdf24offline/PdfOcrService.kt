package com.project10dollar.pdf24offline

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.android.gms.tasks.Tasks
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * On-device OCR. The bundled Latin model works offline after installation.
 * Pages are processed sequentially to keep memory usage predictable.
 */
object PdfOcrService {
    suspend fun extractAllPages(file: File, onProgress: (Int, Int) -> Unit = { _, _ -> }): String =
        withContext(Dispatchers.IO) {
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(descriptor)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                val result = StringBuilder()
                val total = renderer.pageCount
                for (index in 0 until total) {
                    val page = renderer.openPage(index)
                    val bitmap = try {
                        val width = 1500
                        val height = (page.height.toFloat() * width / page.width).toInt().coerceAtLeast(1)
                        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { image ->
                            Canvas(image).drawColor(Color.WHITE)
                            page.render(image, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        }
                    } finally {
                        page.close()
                    }
                    try {
                        val input = InputImage.fromBitmap(bitmap, 0)
                        val text = Tasks.await(recognizer.process(input))
                        result.append("\n\n--- HALAMAN ${index + 1} ---\n")
                        result.append(text.text)
                    } finally {
                        bitmap.recycle()
                    }
                    withContext(Dispatchers.Main) { onProgress(index + 1, total) }
                }
                result.toString().trim()
            } finally {
                recognizer.close()
                renderer.close()
            }
        }
}
