# ColorRobot

An open-source color-sensing robot: ESP32 firmware + a native Android
companion app, talking over Bluetooth Low Energy.

The robot drives a 4-wheel chassis via an L298N motor driver, reads surface
colors with a TCS34725 sensor, and either:

- **drives autonomously**, reacting to the color it sees (forward on white,
  stop on black, turn on green/blue, reverse on red), or
- **drives manually**, via a PS3 DualShock 3 controller over Classic
  Bluetooth.

A phone app (or any BLE Nordic UART client) can watch live sensor data,
trigger white-balance calibration, and send motor commands — and now shows
whether the robot is currently in PS3 (manual) or autonomous (color) mode.

---

## Repo structure

```
ColorRobot/
├── firmware/
│   └── color_robot/        ESP32 Arduino sketch (.ino + supporting .cpp/.h)
├── android-app/             Native Android app (Kotlin + Jetpack Compose)
├── LICENSE                  MIT
└── CONTRIBUTING.md
```

Each component has its own README with setup instructions:

- [`firmware/color_robot/README.md`](firmware/color_robot/README.md)
- [`android-app/README.md`](android-app/README.md)

---

## How it fits together

```
┌─────────────┐   Classic BT    ┌──────────────┐
│ PS3 DS3      │ ─────────────► │              │
│ Controller   │                │   ESP32      │
└─────────────┘                │  (the robot) │
                                │              │
┌─────────────┐   BLE (NUS)     │  TCS34725 ───┼──► color sensor
│ Android App  │ ◄─────────────►│  L298N ──────┼──► 4x DC motors
└─────────────┘                └──────────────┘
```

The ESP32 runs **two Bluetooth stacks simultaneously** — Classic BT for the
PS3 controller, BLE for the phone app. Autonomous color-following only
kicks in when no PS3 controller is connected; the app surfaces this as a
live mode indicator.

---

## Quick start

1. Flash `firmware/color_robot/color_robot.ino` to your ESP32 (see the
   firmware README for required libraries and wiring).
2. Build and install the Android app (see the app README — `./gradlew
   assembleDebug` or open in Android Studio).
3. Power on the robot, open the app, hit **Connect**.

---

## License

MIT — see [LICENSE](LICENSE). Both the firmware and the app are fully
open source; use, modify, and redistribute freely, including for commercial
purposes, with attribution per the license text.

## Contributing

PRs welcome — see [CONTRIBUTING.md](CONTRIBUTING.md) for guidelines on
firmware vs. app changes, coding style, and how to test against real
hardware.
