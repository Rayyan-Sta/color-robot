// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

#include "calibration.h"
#include "config.h"
#include "sensor.h"
#include <Preferences.h>

// ─────────────────────────────────────────────
//  calibration.cpp  —  White balance via NVS
//
//  Multipliers are stored in flash so they survive
//  power cycles. calibrationCapture() does the math:
//  find the dominant channel, scale the others up
//  to match, yielding neutral white output.
// ─────────────────────────────────────────────

static float _wb_r = 1.0f, _wb_g = 1.0f, _wb_b = 1.0f;
static Preferences prefs;

void calibrationLoad() {
  prefs.begin(NVS_NAMESPACE, true);
  _wb_r = prefs.getFloat(NVS_KEY_R, 1.0f);
  _wb_g = prefs.getFloat(NVS_KEY_G, 1.0f);
  _wb_b = prefs.getFloat(NVS_KEY_B, 1.0f);
  prefs.end();
  Serial.printf("[CAL] Loaded WB  R=%.4f  G=%.4f  B=%.4f\n", _wb_r, _wb_g, _wb_b);
}

void calibrationSave(float r, float g, float b) {
  _wb_r = r; _wb_g = g; _wb_b = b;
  prefs.begin(NVS_NAMESPACE, false);
  prefs.putFloat(NVS_KEY_R, r);
  prefs.putFloat(NVS_KEY_G, g);
  prefs.putFloat(NVS_KEY_B, b);
  prefs.end();
  Serial.printf("[CAL] Saved  WB  R=%.4f  G=%.4f  B=%.4f\n", _wb_r, _wb_g, _wb_b);
}

void calibrationReset() {
  calibrationSave(1.0f, 1.0f, 1.0f);
  Serial.println("[CAL] Reset to defaults");
}

void calibrationGet(float &r, float &g, float &b) {
  r = _wb_r; g = _wb_g; b = _wb_b;
}

bool calibrationCapture() {
  uint16_t rr = sensorGetRawR();
  uint16_t rg = sensorGetRawG();
  uint16_t rb = sensorGetRawB();

  if (rr == 0 || rg == 0 || rb == 0) {
    Serial.println("[CAL] Capture failed — zero channel reading");
    return false;
  }

  float maxCh = max({(float)rr, (float)rg, (float)rb});
  calibrationSave(maxCh / rr, maxCh / rg, maxCh / rb);
  return true;
}
