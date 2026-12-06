# Menyiapkan signing key dan pembaruan PDF Reader

Panduan ini menyiapkan identitas rilis permanen. **Jangan mengunggah file keystore atau password ke GitHub sebagai file biasa, issue, chat, atau commit.** Keystore adalah kunci privat yang menentukan identitas semua versi aplikasi.

## 1. Buat signing key pada komputer tepercaya

Pastikan Java JDK tersedia (jalankan `keytool -help`). Jalankan:

```bash
keytool -genkeypair -v \
  -keystore pdfreader-release.jks \
  -alias pdfreader \
  -keyalg RSA -keysize 4096 \
  -validity 10000
```

Buat password kuat untuk keystore dan key. Simpan password di password manager. Isian nama/organisasi pada sertifikat adalah identitas penerbit; jangan memasukkan data sensitif yang tidak diperlukan.

Di Windows PowerShell, perintahnya sama (dapat ditulis satu baris). Di Linux/macOS, batasi akses file:

```bash
chmod 600 pdfreader-release.jks
```

Buat sedikitnya dua cadangan terenkripsi di lokasi aman yang terpisah. Jangan kehilangan keystore atau password. Jika hilang, kamu tidak dapat menandatangani update yang kompatibel dengan instalasi lama.

## 2. Siapkan nilai Base64 untuk GitHub Secret

Linux:

```bash
base64 -w 0 pdfreader-release.jks
```

macOS yang tidak mendukung `-w`:

```bash
base64 < pdfreader-release.jks | tr -d '\\n'
```

Windows PowerShell:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("pdfreader-release.jks"))
```

Salin hasil Base64 langsung ke GitHub Secret. Jangan commit hasil Base64; itu tetap merupakan salinan kunci privat.

## 3. Tambahkan GitHub Actions Secrets

Buka repository → Settings → Secrets and variables → Actions → New repository secret. Tambahkan tepat empat secret:

| Secret | Nilai |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Hasil Base64 file JKS |
| `ANDROID_KEYSTORE_PASSWORD` | Password keystore |
| `ANDROID_KEY_ALIAS` | `pdfreader` |
| `ANDROID_KEY_PASSWORD` | Password key |

Jangan mengirim nilai-nilai ini kepada asisten atau menaruhnya di source code. GitHub menyembunyikan nilai secret setelah disimpan.

## 4. Atur URL manifest publik

Tambahkan GitHub Actions **Variable** (bukan Secret) bernama `UPDATE_MANIFEST_URL` pada Settings → Secrets and variables → Actions → Variables. Isinya harus URL HTTPS publik yang menyajikan JSON manifest.

Contoh bentuk manifest:

```json
{
  "versionCode": 12,
  "versionName": "1.0.1",
  "apkUrl": "https://HOST-PUBLIK/pdf-reader/app-release.apk",
  "sha256": "64-karakter-sha256-dari-apk",
  "releaseNotes": "Perbaikan dan peningkatan"
}
```

Ganti seluruh contoh dengan alamat dan checksum sungguhan. Repository ini privat, sehingga aset GitHub Release di repository ini **tidak dapat diunduh oleh aplikasi tanpa autentikasi**. Jangan menaruh GitHub token di APK. Sebelum updater dipakai pengguna, siapkan hosting publik HTTPS untuk manifest dan APK (misalnya bucket object-storage publik/CDN). Workflow saat ini menyiapkan APK release dan checksum sebagai GitHub Release asset; langkah publikasi ke hosting publik masih memerlukan endpoint/akses hosting tersebut.

## 5. Rilis dan versi

Workflow rilis berjalan saat tag `v*` didorong, misalnya `v1.0.1`. Workflow menggunakan nomor run GitHub sebagai `versionCode` yang meningkat, dan nama tag sebagai `versionName`. APK release ditandatangani menggunakan empat secret di atas.

Contoh perintah setelah secret tersedia:

```bash
git tag v1.0.1
git push origin v1.0.1
```

Jangan membuat tag rilis sebelum empat secret tersedia dan signing key telah dicadangkan.

## 6. Perilaku updater Android

Aplikasi memeriksa manifest HTTPS ketika dibuka dan melalui tombol **Update**. Jika versi baru tersedia, aplikasi menampilkan catatan rilis. Setelah pengguna memilih **Perbarui sekarang**, aplikasi mengunduh APK ke cache privat, memeriksa SHA-256, lalu menyerahkan instalasi kepada Android. Android dapat meminta izin “Install unknown apps” dan selalu menampilkan konfirmasi instalasi untuk aplikasi biasa. APK dengan package name dan sertifikat penandatangan yang sama akan memperbarui aplikasi tanpa menghapus data.

## 7. Penting untuk instalasi pertama

APK debug yang ditandatangani otomatis oleh Android Studio/Gradle tidak dapat diperbarui langsung oleh APK release dengan sertifikat berbeda. Instalasi publik pertama harus berupa APK release yang ditandatangani dengan keystore permanen ini. Jika APK debug sudah terpasang, biasanya perlu mencopotnya lalu memasang APK release; data lokal aplikasi dapat hilang.

## Status saat ini

- Gradle release signing dan GitHub Actions tag workflow telah disiapkan.
- Kode updater HTTPS, verifikasi SHA-256, dan alur instalasi Android telah ditambahkan.
- Belum ada signing key yang dibuat atau Secrets yang dimasukkan.
- Belum ada hosting publik untuk manifest/APK; repository sumber tetap privat.
- Belum dilakukan build, test perangkat, atau rilis APK.
