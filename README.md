# Midnight Lock

PIN / fingerprint lock for selected apps on Android. Works fully offline: no accounts, no servers, no data leaves the phone.

## How it works
- A foreground service watches which app is in front (Usage Access).
- If it is a locked app, the lock screen opens on top (Display over other apps).
- The PIN is stored only as a salted PBKDF2 hash. Fingerprint uses Android BiometricPrompt.

## Build (no PC needed)
1. Upload `project.zip` to the repo root and paste `.github/workflows/android-apk.yml`.
2. GitHub Actions unpacks the zip, builds the debug APK and uploads it as the artifact `MidnightLock-debug-apk`.
3. Download the artifact, unzip it on the phone, install `app-debug.apk`.

## First run
Create a PIN, grant Usage access and Display over other apps, switch on App protection, pick apps.
On some phones also turn off battery optimization for the app.

## Limits
A debug APK is for testing. This is a convenience lock, not protection against a determined attacker (for example someone who can uninstall the app or reboot into safe mode).
Fonts: Cairo and Plus Jakarta Sans, both SIL Open Font License 1.1, bundled in `res/font`.
