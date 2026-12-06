# PDF Reader

A simple Android PDF reader with local, on-device OCR and an optional AI document assistant.

## Features
- Open PDF files using Android's document picker.
- Read pages locally with Android PdfRenderer.
- Run OCR across every page using the bundled ML Kit Latin text-recognition model. OCR does not require an internet connection.
- Connect an optional OpenAI-compatible Chat Completions API over HTTPS.
- Ask AI to translate, explain, summarize, or answer questions about the document.
- Long documents are processed in chunks and hierarchically summarized before the final question, helping the assistant work beyond a single-page context window.

## Privacy and connectivity
- PDF viewing and OCR are performed on the device.
- AI features are optional and require the user's own API endpoint, model name, and API key.
- When an AI action is used, OCR text from the document is sent to the configured AI provider. Do not send sensitive documents unless you trust that provider.
- The API key is stored in the app's private preferences on the device. It is not included in the repository or APK source.
- The OCR model included here is for Latin-script languages. Other scripts may need additional ML Kit recognizers.

## Build
Run `gradle assembleDebug` with Android SDK 35 and Java 17.


## In-app updates and release signing

- The app includes an HTTPS update-manifest checker, SHA-256 verification, and Android's standard APK installation handoff.
- The release build uses a permanent keystore supplied through GitHub Actions Secrets. See [Android signing setup](docs/ANDROID_SIGNING_SETUP.md).
- Update checking remains inactive until the public HTTPS `UPDATE_MANIFEST_URL` Actions variable is configured.
- The source repository is private; the APK and manifest must be mirrored to a public HTTPS distribution host before the installed app can fetch them without credentials.
- Android requires user confirmation to install an APK update. Ordinary apps cannot silently self-install.
