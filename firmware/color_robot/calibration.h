// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

#pragma once

// ─────────────────────────────────────────────
//  calibration.h  —  White balance NVS storage
// ─────────────────────────────────────────────

void calibrationLoad();
void calibrationSave(float r, float g, float b);
void calibrationReset();

// Returns current multipliers into out params
void calibrationGet(float &r, float &g, float &b);

// Compute and save white balance from current raw sensor reading
// Call this while sensor points at a white surface
bool calibrationCapture();
