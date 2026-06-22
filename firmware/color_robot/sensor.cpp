// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

#include "sensor.h"
#include "config.h"
#include "motors.h"
#include "calibration.h"
#include <Adafruit_TCS34725.h>

// ─────────────────────────────────────────────
//  sensor.cpp  —  TCS34725 read + classification
// ─────────────────────────────────────────────

static Adafruit_TCS34725 tcs(
  TCS34725_INTEGRATIONTIME_50MS,
  TCS34725_GAIN_4X
);

static uint16_t _raw_r = 0, _raw_g = 0, _raw_b = 0, _raw_c = 0;

void sensorInit() {
  Wire.begin();
  if (!tcs.begin()) {
    Serial.println("[ERROR] TCS34725 not found! Check SDA/SCL wiring.");
    while (1) delay(100);
  }
  Serial.println("[OK] TCS34725 ready");
}

void sensorRead() {
  tcs.getRawData(&_raw_r, &_raw_g, &_raw_b, &_raw_c);
}

void sensorGetNormalized(uint8_t &r, uint8_t &g, uint8_t &b) {
  if (_raw_c == 0) { r = g = b = 0; return; }

  float wr, wg, wb;
  calibrationGet(wr, wg, wb);

  float fr = (float)_raw_r / _raw_c * wr * 255.0f;
  float fg = (float)_raw_g / _raw_c * wg * 255.0f;
  float fb = (float)_raw_b / _raw_c * wb * 255.0f;

  r = (uint8_t)constrain(fr, 0, 255);
  g = (uint8_t)constrain(fg, 0, 255);
  b = (uint8_t)constrain(fb, 0, 255);
}

uint16_t sensorGetRawR() { return _raw_r; }
uint16_t sensorGetRawG() { return _raw_g; }
uint16_t sensorGetRawB() { return _raw_b; }
uint16_t sensorGetClear(){ return _raw_c; }

DetectedColor sensorClassify(uint8_t r, uint8_t g, uint8_t b) {
  int lum = r + g + b;
  if (lum < COLOR_BLACK_THRESH)  return COLOR_BLACK;
  if (lum > COLOR_WHITE_THRESH)  return COLOR_WHITE;
  if (r > g + COLOR_DIFF_STRONG && r > b + COLOR_DIFF_STRONG) return COLOR_RED;
  if (g > r + COLOR_DIFF_WEAK   && g > b + COLOR_DIFF_WEAK)   return COLOR_GREEN;
  if (b > r + COLOR_DIFF_WEAK   && b > g + COLOR_DIFF_WEAK)   return COLOR_BLUE;
  return COLOR_UNKNOWN;
}

const char* colorName(DetectedColor c) {
  switch (c) {
    case COLOR_RED:     return "RED";
    case COLOR_GREEN:   return "GREEN";
    case COLOR_BLUE:    return "BLUE";
    case COLOR_WHITE:   return "WHITE";
    case COLOR_BLACK:   return "BLACK";
    default:            return "UNKNOWN";
  }
}

// Autonomous color-reaction behavior — customize freely
void colorBehavior(DetectedColor c) {
  switch (c) {
    case COLOR_WHITE: moveForward(SPEED_AUTONOMOUS);  break;
    case COLOR_BLACK: stopAll();                       break;
    case COLOR_RED:   moveBackward(SPEED_AUTONOMOUS); break;
    case COLOR_GREEN: turnLeft(SPEED_AUTONOMOUS);     break;
    case COLOR_BLUE:  turnRight(SPEED_AUTONOMOUS);    break;
    default:          stopAll();                       break;
  }
}
