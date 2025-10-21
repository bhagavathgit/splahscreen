# Reface (Android)

Simple face-swap demo app built with Kotlin, Jetpack Compose, and ML Kit Face Detection.

## Features
- Pick source and target images via the system Photo Picker
- Detect faces on-device (ML Kit)
- Naive face overlay: scale + rotate + feathered mask onto target

## Requirements
- Android Studio Ladybug or later
- Android Gradle Plugin 8.5+
- JDK 17
- Android SDK 26+ (minSdk 26, target/compile 35)

## Getting started
1. Open the project in Android Studio: File > Open > select the project root.
2. Let Gradle sync finish.
3. Run on a device/emulator (Android 8.0+). Real device recommended for better performance.

## Notes
- This is a simple demonstrator, not production-quality face swapping.
- No special storage permissions needed; uses the system Photo Picker/SAF.
- ML Kit runs fully on-device; no network required.

## Modules
- `app`: Android application with Compose UI and face-swap pipeline.

## Tech stack
- Kotlin, Coroutines, ViewModel
- Jetpack Compose, Material3
- Coil for image loading
- ML Kit Face Detection
