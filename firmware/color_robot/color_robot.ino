// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

/*
 * color_robot — Multi-file Arduino project
 * ==========================================
 * Folder structure (all files in same folder as this .ino):
 *
 *   color_robot.ino     <- main entry point (this file)
 *   config.h            <- all pin definitions, constants, tuning values
 *   motors.h/.cpp       <- L298N motor driver for 4 motors
 *   sensor.h/.cpp       <- TCS34725 color sensor + color classification
 *   calibration.h/.cpp  <- white balance load/save via NVS Preferences
 *   ble_server.h/.cpp   <- BLE UART (phone / Base44 app connection)
 *   ps3_control.h/.cpp  <- PS3 Classic BT controller input
 *
 * Bluetooth architecture:
 *   Classic BT  -> PS3 controller  (jvpernis PS3 lib)
 *   BLE         -> Phone / Base44  (Nordic UART Service)
 *   Both run simultaneously on the same ESP32 chip.
 *
 * Libraries required (Arduino Library Manager):
 *   - Adafruit TCS34725
 *   - Adafruit BusIO  (auto-installs with above)
 *   - PS3 Controller Host by Jeffrey van Pernis
 *   ESP32 BLE is built into the ESP32 Arduino core — no extra install.
 *
 * Pairing the PS3 controller (one-time):
 *   1. Flash -> open Serial Monitor 115200
 *   2. Note the printed BT MAC address
 *   3. Use SixaxisPairTool on PC (USB) to write that MAC to controller
 *   4. Unplug USB -> hold PS button -> connects automatically
 *
 * Connecting your phone / Base44 app:
 *   1. Flash -> ESP32 advertises as "ColorRobot" over BLE
 *   2. In Base44 app use Web Bluetooth API to scan + connect
 *   3. Use Nordic UART Service UUID to find the device
 *   4. Send commands as plain text, receive sensor JSON as notifications
 *   Supported commands: CALIBRATE, RESET, DATA, UNPAIR,
 *                       MOTOR:FWD, MOTOR:REV, MOTOR:LEFT,
 *                       MOTOR:RIGHT, MOTOR:STOP
 */

#include "config.h"
#include "motors.h"
#include "sensor.h"
#include "calibration.h"
#include "ble_server.h"
#include "ps3_control.h"

// ── State ─────────────────────────────────────
unsigned long lastSensorRead = 0;

void setup() {
  Serial.begin(115200);
  Serial.println("\n[BOOT] color_robot starting...");

  motorsInit();
  stopAll();

  sensorInit();
  calibrationLoad();
  bleInit();         // BLE for phone/Base44 — starts advertising "ColorRobot"
  controllerInit();  // Classic BT for PS3 controller
}

void loop() {
  // Handle BLE — sends periodic sensor notifications to phone
  bleHandle();

  // Read color sensor at defined interval
  if (millis() - lastSensorRead >= SENSOR_INTERVAL_MS) {
    lastSensorRead = millis();

    sensorRead();
    uint8_t nr, ng, nb;
    sensorGetNormalized(nr, ng, nb);
    DetectedColor color = sensorClassify(nr, ng, nb);

    // Autonomous color behavior only when PS3 controller is NOT connected
    if (!controllerConnected()) {
      colorBehavior(color);
    }

    Serial.printf("[SENSOR] %s  R=%d G=%d B=%d  C=%d\n",
      colorName(color), nr, ng, nb, sensorGetClear());
  }

  // PS3 controller drives motors when connected
  if (controllerConnected()) {
    controllerUpdate();
  }
}
