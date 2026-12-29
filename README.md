# DROPLET AI SYSTEM

Native Android app for Srajan Mineral Water Dhuma. The existing Firebase database ID and application ID are retained.

## Build and tests

Run `./gradlew testDebugUnitTest assembleDebug` with JDK 17+ and Android SDK platform 37 installed. The debug APK is written to `app/build/outputs/apk/debug/`.

The GitHub Actions workflow runs unit tests, installs the debug app on an Android emulator for instrumentation tests, and uploads the debug APK as an artifact.

## Signed releases

Push a version tag such as `v1.0.0` to build and publish a signed APK. Configure these repository Actions secrets first:

- `GOOGLE_SERVICES_JSON_BASE64`: base64-encoded `google-services.json` for the existing Firebase project and application ID.
- `ANDROID_KEYSTORE_BASE64`: base64-encoded release keystore whose key alias is `upload`.
- `ANDROID_STORE_PASSWORD` and `ANDROID_KEY_PASSWORD`: passwords for that keystore.

The release workflow verifies the APK signature and application ID before creating a GitHub Release. Release APKs use version name `1.0.0` and version code `1`; increment both in `app/build.gradle.kts` before subsequent releases.

## Install

Download the APK asset from the GitHub Releases page, open it on an Android device, and allow installation from that download source when Android prompts. The app requires Android 7.0 (API 24) or later.

Firebase sign-in and connected business features require the valid Firebase configuration used to create `GOOGLE_SERVICES_JSON_BASE64`. The debug build displays a configuration notice instead of crashing when that file is unavailable.
