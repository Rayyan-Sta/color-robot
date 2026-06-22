// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

#pragma once
#include <Arduino.h>

// ─────────────────────────────────────────────
//  sensor.h  —  TCS34725 color sensor interface
// ─────────────────────────────────────────────

enum DetectedColor {
  COLOR_UNKNOWN,
  COLOR_RED,
  COLOR_GREEN,
  COLOR_BLUE,
  COLOR_WHITE,
  COLOR_BLACK
};

void sensorInit();

// Read raw RGBC from sensor (stores internally)
void sensorRead();

// Get white-balance-corrected 0–255 values
void sensorGetNormalized(uint8_t &r, uint8_t &g, uint8_t &b);

// Get raw values (for web UI)
uint16_t sensorGetRawR();
uint16_t sensorGetRawG();
uint16_t sensorGetRawB();
uint16_t sensorGetClear();

// Classify normalized RGB into a DetectedColor
DetectedColor sensorClassify(uint8_t r, uint8_t g, uint8_t b);

// Human-readable name
const char* colorName(DetectedColor c);

// React to detected color (autonomous motor behavior)
void colorBehavior(DetectedColor c);
