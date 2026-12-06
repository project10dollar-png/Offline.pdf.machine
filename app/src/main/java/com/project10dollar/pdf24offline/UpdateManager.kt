package com.project10dollar.pdf24offline

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class AppUpdate(
    val versionCode: Long,
    val versionName: String,
    val apkUrl: String,
    val sha256: String,
    val releaseNotes: String
)

sealed class UpdateCheck {
    data object NotConfigured : UpdateCheck()
    data object UpToDate : UpdateCheck()
    data class Available(val update: AppUpdate) : UpdateCheck()
}

object UpdateManager {
    suspend fun check(context: Context): UpdateCheck = withContext(Dispatchers.IO) {
        val manifestUrl = BuildConfig.UPDATE_MANIFEST_URL.trim()
        if (manifestUrl.isBlank()) return@withContext UpdateCheck.NotConfigured
        require(manifestUrl.startsWith("https://", ignoreCase = true)) {
            "Alamat manifest pembaruan harus menggunakan HTTPS."
        }

        val json = readHttpsText(manifestUrl)
        val data = JSONObject(json)
        val update = AppUpdate(
            versionCode = data.getLong("versionCode"),
            versionName = data.getString("versionName"),
            apkUrl = data.getString("apkUrl"),
            sha256 = data.getString("sha256").lowercase(),
            releaseNotes = data.optString("releaseNotes", "Perbaikan dan peningkatan.")
        )
        require(update.versionCode > 0) { "versionCode pada manifest tidak valid." }
        require(update.apkUrl.startsWith("https://", ignoreCase = true)) {
            "URL APK harus menggunakan HTTPS."
        }
        require(update.sha256.matches(Regex("^[a-f0-9]{64}$"))) {
            "Checksum SHA-256 pada manifest tidak valid."
        }

        val installedVersion = if (Build.VERSION.SDK_INT >= 28) {
            context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionCode.toLong()
        }
        if (update.versionCode > installedVersion) UpdateCheck.Available(update)
        else UpdateCheck.UpToDate
    }

    suspend fun downloadAndInstall(context: Context, update: AppUpdate) = withContext(Dispatchers.IO) {
        val connection = (URL(update.apkUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 60_000
            instanceFollowRedirects = true
            requestMethod = "GET"
        }
        val apkFile = File(context.cacheDir, "updates/pdf-reader-update.apk")
        try {
            connection.connect()
            check(connection.url.protocol.equals("https", ignoreCase = true)) { "Unduhan dialihkan ke koneksi non-HTTPS." }
            check(connection.responseCode in 200..299) { "Unduhan APK gagal: HTTP ${connection.responseCode}" }
            apkFile.parentFile?.mkdirs()
            apkFile.delete()
            connection.inputStream.use { input ->
                apkFile.outputStream().use { output -> input.copyTo(output) }
            }
        } finally {
            connection.disconnect()
        }

        val digest = MessageDigest.getInstance("SHA-256")
        apkFile.inputStream().use { input ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
        check(actualHash == update.sha256) { "Checksum APK tidak cocok. File pembaruan ditolak." }

        withContext(Dispatchers.Main) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(settingsIntent)
                return@withContext
            }

            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
        }
    }

    private fun readHttpsText(address: String): String {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 20_000
            instanceFollowRedirects = true
            requestMethod = "GET"
        }
        return try {
            connection.connect()
            check(connection.url.protocol.equals("https", ignoreCase = true)) {
                "Manifest dialihkan ke koneksi non-HTTPS."
            }
            check(connection.responseCode in 200..299) {
                "Pemeriksaan pembaruan gagal: HTTP ${connection.responseCode}"
            }
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
