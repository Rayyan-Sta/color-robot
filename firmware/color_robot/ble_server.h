// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

#pragma once
#include <Arduino.h>

// ─────────────────────────────────────────────
//  ble_server.h  —  BLE UART for phone / Base44
//
//  Uses Nordic UART Service (NUS) — the standard
//  BLE equivalent of a serial port. Base44 app
//  connects, sends commands, receives sensor JSON.
//
//  Commands phone can send (plain text):
//    CALIBRATE   → trigger white balance capture
//    RESET       → reset WB to 1.0/1.0/1.0
//    SET_WB:r,g,b→ save manual WB multipliers to NVS
//    DATA        → request one sensor JSON packet
//    MOTOR:FWD   → move forward
//    MOTOR:REV   → move backward
//    MOTOR:LEFT  → turn left
//    MOTOR:RIGHT → turn right
//    MOTOR:STOP  → stop all motors
//
//  ESP32 pushes sensor JSON automatically every
//  BLE_NOTIFY_INTERVAL ms when phone is connected.
// ─────────────────────────────────────────────

void bleInit();           // start BLE advertising
void bleHandle();         // call every loop() — sends periodic notifications
bool bleConnected();      // true when a phone is connected
void bleSend(String msg); // send a string to connected phone
