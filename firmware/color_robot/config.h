// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

#pragma once

// ─────────────────────────────────────────────
//  config.h  —  All pins, constants, and tuning
//  Edit this file to match your wiring.
// ─────────────────────────────────────────────

// ── BLE (phone / Base44 app) ─────────────────
// ESP32 advertises as this name — what shows up
// in your phone's Bluetooth scan list.
#define BLE_DEVICE_NAME   "ColorRobot"

// Nordic UART Service UUIDs (standard, don't change)
#define BLE_SERVICE_UUID  "6E400001-B5A3-F393-E0A9-E50E24DCCA9E"
#define BLE_RX_UUID       "6E400002-B5A3-F393-E0A9-E50E24DCCA9E"  // phone → ESP32
#define BLE_TX_UUID       "6E400003-B5A3-F393-E0A9-E50E24DCCA9E"  // ESP32 → phone

// Max paired phones remembered (stored in NVS)
#define BLE_MAX_PAIRED    2

// ── PS3 controller (Classic Bluetooth) ───────
// MAC of THIS ESP32 — write to controller via SixaxisPairTool
#define PS3_BT_MAC        "00:00:00:17:08:45"
#define PS3_DEADZONE      15    // analog stick deadzone (0-128 scale)

// ── Motor pins (L298N) ───────────────────────
// Left side  (front-left = A, rear-left = C)
#define PIN_ENA     25
#define PIN_IN1     26
#define PIN_IN2     27
#define PIN_ENC     33
#define PIN_IN5     32
#define PIN_IN6     34   // NOTE: GPIO35 is input-only, use 34

// Right side (front-right = B, rear-right = D)
#define PIN_ENB     14
#define PIN_IN3     12
#define PIN_IN4     13
#define PIN_END     15
#define PIN_IN7      2
#define PIN_IN8      4

// ── Motor PWM settings ───────────────────────
#define PWM_CH_A    0
#define PWM_CH_B    1
#define PWM_CH_C    2
#define PWM_CH_D    3
#define PWM_FREQ    1000
#define PWM_RES     8      // 8-bit: 0-255

// ── Motor speed limits ───────────────────────
#define SPEED_MAX        200   // default max speed (0-255)
#define SPEED_TURN       160   // speed used for button turns
#define SPEED_AUTONOMOUS 150   // speed for autonomous color behavior

// ── Color sensor (TCS34725) ──────────────────
// I2C: SDA=GPIO21, SCL=GPIO22 (ESP32 default)
#define SENSOR_INTERVAL_MS   100   // how often to read sensor (ms)
#define BLE_NOTIFY_INTERVAL  500   // how often to push sensor data over BLE (ms)

// Color classification thresholds
#define COLOR_BLACK_THRESH  60
#define COLOR_WHITE_THRESH  600
#define COLOR_DIFF_STRONG   40
#define COLOR_DIFF_WEAK     20

// ── NVS keys ─────────────────────────────────
#define NVS_NAMESPACE   "wb"
#define NVS_KEY_R       "r"
#define NVS_KEY_G       "g"
#define NVS_KEY_B       "b"
