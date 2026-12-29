# DROPLET AI SYSTEM

Native Android app for Srajan Mineral Water Dhuma. The existing Firebase database ID and application ID are retained.

## Build and tests

Run `./gradlew testDebugUnitTest assembleDebug` with JDK 17+ and Android SDK platform 36 installed. The debug APK is written to `app/build/outputs/apk/debug/`.

The GitHub Actions workflow cleans the build, runs unit and emulator instrumentation tests, installs the debug APK, verifies its ZIP and SHA-256, and uploads the APK directly with its checksum and a ZIP copy. A successful signed-release workflow also verifies installation and ZIP integrity before uploading the release APK artifact and publishing the APK.

## Signed releases

Push a version tag such as `v1.0.0` to build and publish a signed APK. Configure these repository Actions secrets first:

- `GOOGLE_SERVICES_JSON_BASE64`: base64-encoded `google-services.json` for the existing Firebase project and application ID.
- `ANDROID_KEYSTORE_BASE64`: base64-encoded release keystore whose key alias is `upload`.
- `ANDROID_STORE_PASSWORD` and `ANDROID_KEY_PASSWORD`: passwords for that keystore.

The release workflow verifies the APK signature and application ID before creating a GitHub Release. Release APKs use version name `1.0.0` and version code `1`; increment both in `app/build.gradle.kts` before subsequent releases.

## Install

Download the APK asset from the GitHub Releases page, open it on an Android device, and allow installation from that download source when Android prompts. The app requires Android 7.0 (API 24) or later.

Firebase sign-in and connected business features require the valid Firebase configuration used to create `GOOGLE_SERVICES_JSON_BASE64`. The debug build displays a configuration notice instead of crashing when that file is unavailable. Admin access requires the verified admin Google account and a device-local passcode; the passcode is not provisioned from the repository. Local portal state and passcode hashes are excluded from Android backup and device transfer.
