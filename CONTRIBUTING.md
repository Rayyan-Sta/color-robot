# Contributing to ColorRobot

Thanks for considering a contribution! This project has two very different
codebases living side by side — an embedded C++ Arduino sketch and a native
Android/Kotlin app — so a few things differ depending on which half you're
touching.

## Ground rules

- All contributions are licensed under the repo's [MIT License](LICENSE) by
  virtue of being submitted — no separate CLA needed.
- Keep firmware and app changes in **separate PRs** where possible, even if
  a feature spans both (e.g. the PS3-mode-indicator feature touched
  `ble_server.cpp` on the firmware side and `RobotData.kt` /
  `ColorSensorCard.kt` on the app side — those could reasonably be one PR
  since they're tightly coupled, but unrelated changes should be split).
- Add the SPDX header to any new source file:

  ```
  // SPDX-License-Identifier: MIT
  // Copyright (c) 2026 Rayyan-Sta
  // Part of the ColorRobot project — see LICENSE in the repo root.
  ```

## Firmware (`firmware/color_robot/`)

- Written for the **ESP32 Arduino core**. Stick to Arduino-style C++
  (no STL-heavy code, be mindful of flash/RAM constraints).
- If you change the BLE JSON protocol (add/remove/rename a field), update:
  - `ble_server.cpp`'s `buildSensorJson()`
  - The protocol section in `firmware/color_robot/README.md`
  - The Android app's `RobotData.kt` parser, and `android-app/README.md`
  - This keeps firmware and app from silently drifting apart.
- Test on real hardware before submitting — there's no ESP32 simulator in
  CI for this project. Note in your PR description what hardware/board
  revision you tested on.
- Pin assignment changes: double check against the ESP32's input-only pins
  (34, 35, 36, 39) before assigning anything to a motor output.

## Android app (`android-app/`)

- Kotlin + Jetpack Compose, MVVM-ish: `BleManager` (singleton) →
  `RobotViewModel` (StateFlow) → Compose UI.
- No third-party BLE library — please keep it that way unless there's a
  strong reason; the built-in `android.bluetooth` APIs are sufficient for
  this protocol and keep the dependency surface small.
- BLE callbacks land on a background thread. Don't touch Compose state
  directly from `BluetoothGattCallback` — go through the `StateFlow`s in
  `BleManager`/`RobotViewModel` like the existing code does.
- Remember the 20-byte BLE chunking — any change to outgoing commands
  must still pass through the existing chunked `sendCommand()` path.
- Web Bluetooth doesn't apply here (this is native), but if you're porting
  to iOS or web, please open an issue first to discuss — happy to support
  multiple clients against the same firmware protocol.
- BLE doesn't work in the Android emulator. Test on a real device.

## Reporting issues

Please include:
- Which half (firmware/app) is affected
- ESP32 board / Android device + OS version
- Steps to reproduce
- Relevant log output (the app's in-app Log panel is useful for BLE issues)

## Feature ideas / protocol changes

Open an issue first for anything that changes the BLE wire protocol or adds
new hardware — happy to discuss design before a big PR lands.
