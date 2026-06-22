# ColorRobot Firmware

ESP32 Arduino sketch for a 4-wheel robot that reads surface colors and either
drives autonomously or responds to a PS3 controller.

## Hardware

| Component | Notes |
|---|---|
| ESP32 dev board | Runs Classic BT (PS3) and BLE (phone) simultaneously |
| L298N motor driver | Drives 4 DC motors (front/rear, left/right) |
| TCS34725 color sensor | I²C — SDA → GPIO21, SCL → GPIO22 |
| PS3 DualShock 3 (or clone) | Paired over Classic Bluetooth |

⚠️ When wiring motor driver pins, avoid GPIO34–39 — these are **input-only**
on the ESP32 and cannot drive a motor output. See the comments in
`config.h` for the full pin map and a flagged known issue with `PIN_IN6`.

## Required libraries (Arduino Library Manager)

1. **Adafruit TCS34725** (pulls in **Adafruit BusIO** automatically)
2. **PS3 Controller Host** by Jeffrey van Pernis
3. **ESP32 BLE** — bundled with the ESP32 Arduino core, no separate install

Board package: install the **ESP32** boards package (by Espressif) via
Boards Manager if you haven't already.

Optional: **Bluepad32** as a fallback for clone PS3 controllers that don't
pair cleanly with the primary library — see comments in `ps3_control.cpp`.

## Flashing

1. Open `color_robot.ino` in the Arduino IDE (or `arduino-cli` / PlatformIO).
2. Select your ESP32 board and port.
3. Before first pairing a PS3 controller: flash, open Serial Monitor, note
   the ESP32's Bluetooth MAC address printed on boot, and update
   `PS3_BT_MAC` in `config.h` (the value in the repo is a placeholder).
4. Upload.

## File overview

```
color_robot.ino       setup() / loop() — ties everything together
config.h              Pin definitions, tuning constants, PS3 MAC
motors.h/.cpp          L298N 4-motor PWM driver (ESP32 ledc API)
sensor.h/.cpp          TCS34725 read, white-balance correction, classification
calibration.h/.cpp     White-balance multipliers persisted to NVS flash
ble_server.h/.cpp      BLE Nordic UART Service — phone/app communication
ps3_control.h/.cpp     PS3 Classic Bluetooth controller input
```

## Behavior

- **Autonomous mode** is active whenever no PS3 controller is connected.
  The robot classifies the sensor reading and reacts: WHITE → forward,
  BLACK → stop, RED → backward, GREEN → turn left, BLUE → turn right,
  UNKNOWN → stop.
- **Manual mode** takes over automatically the moment a PS3 controller
  connects — analog sticks drive independent left/right tank-drive motors,
  with face/d-pad buttons as a digital fallback.
- The current mode (PS3 connected or not) is exposed to the BLE app via
  the `ps3` field in the sensor JSON — see protocol below.

## BLE protocol (Nordic UART Service)

```
Service UUID : 6E400001-B5A3-F393-E0A9-E50E24DCCA9E
RX char      : 6E400002-B5A3-F393-E0A9-E50E24DCCA9E  (app → robot, write)
TX char      : 6E400003-B5A3-F393-E0A9-E50E24DCCA9E  (robot → app, notify)
```

All traffic is plain UTF-8 text. **Outgoing notifications are chunked to 20
bytes** — clients must buffer until a `\n` terminator before parsing.

### Sensor JSON (pushed every 500 ms)

```json
{
  "rr": 1200, "rg": 980, "rb": 870, "rc": 3500,
  "nr": 210,  "ng": 175, "nb": 155,
  "wbr": 1.0833, "wbg": 1.1250, "wbb": 1.2500,
  "color": "RED",
  "ps3": false
}
```

| Field | Meaning |
|---|---|
| `rr/rg/rb/rc` | Raw 16-bit RGBC from the sensor |
| `nr/ng/nb` | Normalized 0–255 RGB after white-balance correction |
| `wbr/wbg/wbb` | Active white-balance multipliers |
| `color` | `RED \| GREEN \| BLUE \| WHITE \| BLACK \| UNKNOWN` |
| `ps3` | `true` if a PS3 controller is currently connected (manual mode) |

### Commands (app → robot)

| Command | Effect |
|---|---|
| `CALIBRATE` | Capture white balance from the current surface |
| `RESET` | Reset white balance to 1.0 multipliers |
| `SET_WB:r,g,b` | Manually set WB multipliers, e.g. `SET_WB:1.08,1.13,1.25` |
| `DATA` | Request one immediate sensor JSON |
| `UNPAIR` | Clear all stored BLE pairings on the robot |
| `MOTOR:FWD` / `REV` / `LEFT` / `RIGHT` / `STOP` | Manual motor control over BLE |

## Known issues

- `PIN_IN6` in `config.h` is flagged as assigned to an input-only GPIO —
  confirm your wiring and pin map before relying on that motor channel.
- `PS3_BT_MAC` ships as a placeholder; you must replace it with your
  ESP32's real MAC before PS3 pairing will work.
