# AshtonModder v1.5

An offline reference and file-catalog app for Samsung SCH-S738C owners on
Android 4.0.4–4.4. The app uses the native Holo dark theme and does not root,
unlock, enter recovery, run ADB, install APKs, or change device partitions.

## Features

- Checks the reported model and Android API range without making changes.
- Keeps a private catalog of user-selected ROM/mod ZIP files; it only copies
  and fingerprints files and never extracts or executes them.
- Reads APK package details and a SHA-256 digest without installing the APK.
- Provides backup and recovery safety guidance.
- Exports a documentation-only reference ZIP. It is **not flashable** and is
  not accepted as a stock-recovery installer.

## Stock recovery signing

Samsung stock recovery validates packages using trusted signing keys. An
unofficial package cannot be made compatible by signing it with a locally
generated key. This project does not bypass that check. Only Samsung/carrier
packages signed by a key trusted by the device can be installed by stock
recovery. The safe reference ZIP contains no firmware, installer scripts,
partition operations, or device-changing commands.

## Build

Requirements: JDK 17 or newer, Android SDK Platform 35, Android Build Tools
35.0.0, and Gradle 8.7.

```sh
./gradlew assembleDebug
python3 tools/build-safe-reference-zip.py
python3 tools/build-download-page.py
```

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. The reference
ZIP is written under `generated-artifacts/`; generated packages are intentionally
excluded from Git.

The APK is a debug build signed with the local Android debug key. It is suitable
for testing, not a production release signature.
