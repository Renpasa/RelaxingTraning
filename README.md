# RelaxingTraning

Android prototype for capturing real-time Garmin wearable data, charting it on the phone, and forwarding JSON over Bluetooth to another device (for example, a VR headset).

## What it does

- Pairs with and receives data from Garmin devices through the Garmin Health Companion SDK.
- Displays charts for heart rate, HRV, respiration, stress, SpO2, steps, calories, floors, intensity minutes, body battery, and accelerometer data when supported by the paired device.
- Records readings as JSON in `/storage/emulated/0/Download/GarminCompanionSdk/Files/`.
- Can open an RFCOMM Bluetooth connection to a second device and stream the same JSON records.

## Stack

Android app in Java, Gradle 7.4, compile SDK 33, minimum SDK 26. Uses the Garmin Health Companion SDK, MPAndroidChart, Room, Gson, and AndroidX.

## Build notes

The app expects the Garmin Health Companion SDK license and library files to be provided locally. The repository includes `app/libs/garmin-health-companion-sdk.aar` and `app/libs/classes.jar`; the original build instructions from Garmin are in `app/README.txt`.

This checkout records a research build against `compileSdkVersion 33` with application ID `tw.ncuedu.GarminStreaming`; expect to update Gradle and Android tooling before rebuilding on a current Android Studio.

## Status and license

This is an early research/coursework prototype, not a maintained or production app. It contains code derived from the Garmin Health SDK sample app; those files and the bundled Garmin SDK remain subject to Garmin's license terms. There is no repository `LICENSE` file, so do not treat the repository as freely reusable or redistribute the Garmin SDK without checking those terms.
