package com.project10dollar.pdf24offline

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AiConfig(val endpoint: String, val apiKey: String, val model: String)

object AiAssistant {
    suspend fun respond(config: AiConfig, documentText: String, instruction: String): String =
        withContext(Dispatchers.IO) {
            require(config.endpoint.startsWith("https://", ignoreCase = true)) {
                "Alamat AI harus menggunakan HTTPS."
            }
            require(config.apiKey.isNotBlank()) { "Masukkan API key AI terlebih dahulu." }
            require(config.model.isNotBlank()) { "Masukkan nama model AI." }

            val normalized = documentText.trim()
            require(normalized.isNotEmpty()) { "Belum ada teks dokumen. Jalankan OCR terlebih dahulu." }

            // Keep each request bounded. For long documents, create compact section notes first,
            // then ask the model to answer using those notes and the user's instruction.
            val chunks = splitIntoChunks(normalized, 10000)
            if (instruction.startsWith("Terjemahkan", ignoreCase = true) && chunks.size > 1) {
                return@withContext chunks.mapIndexed { index, chunk ->
                    call(config, "Terjemahkan seluruh bagian ${index + 1} dari ${chunks.size} ke Bahasa Indonesia. Jangan meringkas atau menghilangkan kalimat, angka, nama, maupun istilah. Pertahankan urutan dan struktur teks.\n\n$chunk")
                }.joinToString("\n\n")
            }
            val context = if (chunks.size <= 1) {
                normalized
            } else {
                var notes = chunks.mapIndexed { index, chunk ->
                    call(config, "Buat catatan ringkas tetapi lengkap dari bagian ${index + 1} dari ${chunks.size} dokumen. Pertahankan nama, tanggal, angka, argumen, definisi, dan kesimpulan penting. Jangan menambahkan fakta.\n\n$chunk")
                }.joinToString("\n\n")
                // Hierarchical compression keeps even very long documents within a bounded context.
                while (notes.length > 10000) {
                    val noteParts = splitIntoChunks(notes, 10000)
                    notes = noteParts.mapIndexed { index, part ->
                        call(config, "Padatkan catatan bagian ${index + 1} menjadi butir-butir fakta dan gagasan inti. Pertahankan detail penting dan jangan mengarang.\n\n$part")
                    }.joinToString("\n\n")
                }
                notes
            }
            call(
                config,
                "Anda adalah asisten pembaca dokumen. Gunakan hanya isi dokumen yang diberikan. Jika informasi tidak tersedia, katakan dengan jelas. Jawab dalam Bahasa Indonesia kecuali pengguna meminta bahasa lain.\n\nRINGKASAN/KONTEKS DOKUMEN:\n$context\n\nTUGAS PENGGUNA:\n$instruction"
            )
        }

    private fun splitIntoChunks(text: String, limit: Int): List<String> {
        val chunks = mutableListOf<String>()
        var start = 0
        while (start < text.length) {
            var end = min(start + limit, text.length)
            if (end < text.length) {
                val boundary = text.lastIndexOf('\n', end)
                if (boundary > start + limit / 2) end = boundary
            }
            chunks += text.substring(start, end).trim()
            start = end
        }
        return chunks.filter { it.isNotBlank() }
    }

    private fun call(config: AiConfig, prompt: String): String {
        val connection = (URL(config.endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 90000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Authorization", "Bearer ${config.apiKey}")
        }
        try {
            val body = JSONObject()
                .put("model", config.model)
                .put("messages", JSONArray().put(
                    JSONObject().put("role", "user").put("content", prompt)
                ))
                .put("temperature", 0.2)
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val detail = runCatching { JSONObject(response).optString("error") }.getOrNull()
                throw IllegalStateException("AI API ($code): ${detail?.takeIf { it.isNotBlank() } ?: response.take(500)}")
            }
            val json = JSONObject(response)
            return json.getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").getString("content").trim()
        } finally {
            connection.disconnect()
        }
    }
}
