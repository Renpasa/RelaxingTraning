# RelaxingTraning

![Android](https://img.shields.io/badge/Android-API%2026%2B-3ddc84?logo=android&logoColor=white)
![Java](https://img.shields.io/badge/Java-8-007396?logo=openjdk&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-7.4-02303a?logo=gradle&logoColor=white)

An Android research prototype for capturing real-time Garmin wearable data, charting physiological signals on the phone, and forwarding JSON records over Bluetooth to a second device such as a VR headset.

## Table of Contents

- [Overview](#overview)
- [How It Works](#how-it-works)
- [Features](#features)
- [Requirements](#requirements)
- [Build and Run](#build-and-run)
- [Project Structure](#project-structure)
- [Permissions and Privacy](#permissions-and-privacy)
- [Status and Licensing](#status-and-licensing)

## Overview

This project explores a local, phone-centered pipeline for physiological data:

1. Pair with a Garmin wearable through the Garmin Health Companion SDK.
2. Receive and display supported metrics in real time.
3. Record readings as JSON on the Android device.
4. Optionally open an RFCOMM Bluetooth connection and stream the same JSON records to another device.

It was built as a research/coursework prototype rather than a maintained consumer application.

## How It Works

```mermaid
flowchart LR
    Garmin["Garmin wearable"] -->|Garmin Health Companion SDK| Android["Android app<br/>charts + JSON writer"]
    Android -->|local JSON files| Storage["Download/GarminCompanionSdk/Files"]
    Android -->|Bluetooth RFCOMM| Peer["Second device<br/>(VR headset / companion app)"]
```

## Features

- Pairs with and receives data from Garmin devices through the Garmin Health Companion SDK.
- Displays charts for metrics supported by the paired device:
  - heart rate and heart rate variability
  - respiration, stress, SpO2, and body battery
  - steps, calories, floors, intensity minutes
  - accelerometer data
- Writes JSON records to `/storage/emulated/0/Download/GarminCompanionSdk/Files/`.
- Streams records over an RFCOMM Bluetooth connection to another device.
- Includes a USB transfer activity and device/settings screens inherited from the Garmin sample flow.

## Requirements

- Android Studio with Android SDK 33 (compile SDK and target SDK 33; minimum SDK 26)
- Gradle 7.4
- A Garmin Health Companion SDK license and the SDK artifacts expected in `app/libs/`
- A compatible Garmin wearable for live data collection

The repository includes `app/libs/garmin-health-companion-sdk.aar` and `app/libs/classes.jar` from the research build. The original Garmin instructions are preserved in `app/README.txt`; follow Garmin's license and integration steps if you rebuild with your own application ID.

## Build and Run

1. Clone the repository and open the project in Android Studio with SDK 33 installed.
2. Ensure `app/libs/` contains the required Garmin artifacts and that any required Garmin license file is configured according to `app/README.txt`.
3. Let Android Studio generate or import the Gradle wrapper, or run Gradle 7.4 to build the app. The repository does not include the `gradlew` launcher script.
4. Build and install the `app` module on an Android device with a Garmin wearable paired.

The historical build configuration uses `compileSdkVersion 33`, `minSdkVersion 26`, and application ID `tw.ncuedu.GarminStreaming`. Update Gradle and Android SDK versions before building on a current Android Studio release.

Local SDK paths belong in `local.properties`; that file is ignored and must not be committed.

## Project Structure

```text
RelaxingTraning/
├── app/
│   ├── libs/                 # Garmin Health Companion SDK artifacts
│   ├── README.txt            # Original Garmin sample integration instructions
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/garmin/garminhealth/
│       │   ├── MainActivity.java
│       │   ├── OtherDeviceBluetoothManager.java
│       │   ├── AcceptThread.java
│       │   ├── UsbTransferActivity.kt
│       │   └── ui/           # Charts, pairing, settings, and device screens
│       └── res/              # Layouts, strings, icons, and drawables
├── build.gradle
├── settings.gradle
└── gradle/wrapper/           # Gradle 7.4 wrapper properties and JAR
```

## Permissions and Privacy

- The manifest declares Bluetooth, location, storage, phone-state, contact, and call-related permissions from the Garmin sample. Review and reduce these permissions before any production or non-research use.
- Health data is written locally on the device and is only forwarded over Bluetooth when the user starts that flow.
- `local.properties`, IDE metadata, and Gradle caches are machine-specific and ignored by Git. Do not commit them.
- No real participant data is included in the repository.

## Status and Licensing

This is an early research/coursework prototype, not a maintained or production application. It contains code derived from the Garmin Health SDK sample app, and those files plus the bundled Garmin SDK remain subject to Garmin's license terms.

Original project code is licensed under the MIT License; see `LICENSE` for the full text. The bundled Garmin Health SDK artifacts and files derived from the Garmin sample app remain subject to Garmin's license terms and are not relicensed by the MIT License.
