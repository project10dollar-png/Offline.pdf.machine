# PDF Reader for Android

A simple, offline-first Android PDF reader.

## Features
- Open PDF files using Android's document picker.
- Render and read one page at a time.
- Previous/next page navigation and page counter.
- Local processing: selected documents are copied to the app cache only for reading; no upload or account is required.

## Build
Pushes to `main` can be built with the **Android APK** GitHub Actions workflow. The debug APK is uploaded as a workflow artifact.

## Technology
- Kotlin
- Jetpack Compose + Material 3
- Android `PdfRenderer` API

This project is a basic reader, not a PDF editor or PDF conversion toolbox.
