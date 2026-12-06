# Android In-App Update and Release Signing Plan

Status: design recorded; implementation and release signing are not yet enabled.

## Goal

Allow an installed PDF Reader app to discover and install future versions from inside the app, without requiring the user to manually find and download each APK. Android will still show its normal installation confirmation unless the device is specially managed or privileged.

## Non-negotiable identity requirements

- Keep the Android `applicationId` / package name unchanged across releases.
- Keep the release signing key and signing certificate unchanged across releases.
- Increase `versionCode` for every published update; update `versionName` for the human-readable version.
- Build the first user-facing installable release with the permanent release key. A debug-signed APK cannot be updated in place by an APK signed with a different release key; switching from an already-installed debug build may require uninstalling it first.
- Back up the keystore securely in at least two controlled locations. Never commit the keystore, passwords, private key material, or encoded keystore to Git.

## Signing setup

Create a dedicated Java keystore (JKS or PKCS12) on a trusted machine. Keep its file and passwords outside the repository. Add these GitHub Actions repository secrets only after the owner has created the key:

- `ANDROID_KEYSTORE_BASE64`: Base64-encoded keystore file.
- `ANDROID_KEYSTORE_PASSWORD`: keystore password.
- `ANDROID_KEY_ALIAS`: signing key alias.
- `ANDROID_KEY_PASSWORD`: signing key password.

The workflow should decode the keystore into a temporary runner-only location, configure Gradle release signing from environment variables, build the release APK, and remove temporary key material after the job. Do not print secrets or signing configuration values in logs.

## Update distribution

The source repository can remain private. The installed app must be able to fetch update metadata and the APK without embedding a GitHub personal access token or any other long-lived secret.

Preferred distribution contract: a public HTTPS endpoint hosting a small JSON manifest and the signed APK. Example manifest:

```json
{
  "versionCode": 2,
  "versionName": "1.1.0",
  "apkUrl": "https://updates.example.invalid/pdf-reader/PDF-Reader-2.apk",
  "sha256": "REPLACE_WITH_REAL_SHA256",
  "releaseNotes": "Bug fixes and improvements",
  "mandatory": false
}
```

The example URL and checksum are placeholders, not live endpoints. Choose and configure the hosting provider before enabling the updater. GitHub Releases can be an alternative only if the release assets are publicly accessible to the app without private credentials.

## App updater behavior

1. Check the manifest over HTTPS on app launch (with a sensible frequency limit) and via a manual “Check for updates” action.
2. Compare remote `versionCode` with the installed package version.
3. Display the available version and release notes; do not download or install without user action.
4. Download the APK to app-private storage over HTTPS.
5. Verify the downloaded APK's SHA-256 against the manifest before opening the Android package installer.
6. Hand off installation to Android using a correctly configured FileProvider or PackageInstaller flow.
7. Explain and guide the user through Android's “Install unknown apps” permission if required. Never claim that an ordinary app can silently install its own update.
8. Preserve app data by using the same package name and signing certificate.

## CI/CD release workflow

- Trigger a release build only from an intentional version tag or release workflow, not every arbitrary development push.
- Validate that `versionCode` is greater than the previously published version.
- Build and sign the release APK with the permanent key.
- Calculate SHA-256 from the exact APK that will be distributed.
- Publish the APK and manifest to the selected HTTPS update host.
- Keep source code private if desired; expose only the update manifest and release APK.

## Security and operational safeguards

- Never place a GitHub token, keystore, or signing password in the APK, source tree, manifest, or public update server.
- Use HTTPS and verify the APK checksum before installation. The checksum detects corruption; Android's package-signature verification remains essential for publisher identity.
- Restrict who can publish update artifacts and protect release workflow permissions.
- Test upgrades from one signed release to the next on a device before distributing broadly.
- Keep the previous known-good APK available for recovery, while remembering Android will still enforce signing identity.

## Current implementation status

The updater code, FileProvider installer handoff, Gradle release-signing configuration, tag-based signed-release workflow, checksum generation, and setup guide have now been added on `feature/ocr-ai-reader`. No signing key has been generated, no GitHub Secrets or Actions variable have been configured, no public update host has been selected, and no APK build/test/release has been run. GitHub Release assets in this private repository are not directly downloadable by an unauthenticated installed app; public HTTPS hosting for the manifest and APK remains required before in-app updates can operate for users.
