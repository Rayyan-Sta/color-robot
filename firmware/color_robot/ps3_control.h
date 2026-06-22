// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

#pragma once

// ─────────────────────────────────────────────
//  ps3_control.h  —  PS3 Bluetooth controller
// ─────────────────────────────────────────────

void controllerInit();       // start BT, register callbacks
void controllerUpdate();     // call every loop() when connected
bool controllerConnected();  // returns true when controller is live
