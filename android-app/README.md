# ColorRobot Android App

> Part of the [ColorRobot](../README.md) project. Licensed under [MIT](../LICENSE).

Native Android (Kotlin + Jetpack Compose) companion app for the `color_robot`
ESP32 robot. Connects over BLE using the Nordic UART Service, shows live color
sensor data, and sends motor/calibration commands.

## ⚠️ One-time setup step

This project includes the Gradle wrapper **scripts** (`gradlew`, `gradlew.bat`)
but not the wrapper **jar** binary (`gradle/wrapper/gradle-wrapper.jar`), since
it couldn't be downloaded in the environment this was built in.

**Easiest fix:** just open this folder in **Android Studio**. It detects the
missing wrapper jar automatically and offers to regenerate it on sync — click
"OK" / "Sync Now" and it downloads it for you.

**Or, from a terminal**, if you have Gradle installed locally (e.g. via
`brew install gradle` or similar):

```bash
gradle wrapper --gradle-version 8.7
```

This generates the missing `gradle/wrapper/gradle-wrapper.jar`. After that,
`./gradlew assembleDebug` will work directly.

## Building

```bash
./gradlew assembleDebug
```

The debug APK will be at `app/build/outputs/apk/debug/app-debug.apk`. Install
it with:

```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

Or just hit **Run ▶** in Android Studio with your phone connected (USB
debugging enabled) or an emulator running.

## Requirements

- Android Studio (Iguana or newer recommended) or a terminal with JDK 17 + Gradle
- A physical Android device for testing — **BLE doesn't work in the standard
  emulator**, so use a real phone via USB or wireless debugging
- minSdk 26 (Android 8.0+)

## What it does

- Scans for a BLE device named **"ColorRobot"** advertising the Nordic UART
  Service (`6E400001-...`)
- Subscribes to sensor notifications, buffering 20-byte BLE chunks until a
  full JSON line (`\n`-terminated) is received
- Shows the detected color (RED/GREEN/BLUE/WHITE/BLACK/UNKNOWN) as a large
  swatch, plus raw RGBC and normalized RGB bars
- Live mode indicator showing whether the robot is under PS3 (manual) or
  autonomous (color-following) control
- D-pad style motor control (Forward/Reverse/Left/Right/Stop)
- Calibration controls: `CALIBRATE`, `RESET`, manual `SET_WB:r,g,b`
- Expandable **Advanced** panel for raw commands and `UNPAIR`
- Expandable **Log** panel showing sent/received/error messages with timestamps
- Auto-reconnect once after an unexpected disconnect
- Runtime permission handling for `BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT`
  (Android 12+) or `ACCESS_FINE_LOCATION` (Android 8–11)

## Project structure

```
app/src/main/java/com/colorrobot/app/
├── MainActivity.kt           Permission handling, app entry point
├── ble/
│   ├── BleManager.kt         Core BLE: scan, connect, GATT, chunking
│   └── BleState.kt           Connection state sealed class
├── model/
│   ├── RobotData.kt          Sensor data model + JSON parsing
│   ├── DetectedColor.kt      Color enum
│   └── LogEntry.kt           Log line model
├── ui/
│   ├── MainScreen.kt         Top bar, status chip, expandable sections
│   ├── ColorSensorCard.kt    Color swatch + RGB bars + calibration buttons
│   ├── MotorControlCard.kt   D-pad motor controls
│   ├── AdvancedCard.kt       Manual WB, raw command, unpair
│   ├── LogCard.kt            Scrolling sent/received log
│   └── Theme.kt              Material 3 color scheme
└── viewmodel/
    └── RobotViewModel.kt     Exposes BLE state/data as StateFlow to UI
```

## BLE protocol reference

Service: `6E400001-B5A3-F393-E0A9-E50E24DCCA9E`
RX (write): `6E400002-B5A3-F393-E0A9-E50E24DCCA9E`
TX (notify): `6E400003-B5A3-F393-E0A9-E50E24DCCA9E`

Commands: `CALIBRATE`, `RESET`, `SET_WB:r,g,b`, `DATA`, `UNPAIR`,
`MOTOR:FWD|REV|LEFT|RIGHT|STOP`

Sensor JSON includes a `ps3` boolean indicating whether a PS3 controller is
currently connected to the robot (manual mode) or not (autonomous color
mode). See [`firmware/color_robot/README.md`](../firmware/color_robot/README.md)
for the full protocol spec.
