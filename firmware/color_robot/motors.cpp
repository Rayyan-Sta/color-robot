// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

#include "motors.h"
#include "config.h"
#include <Arduino.h>

// ─────────────────────────────────────────────
//  motors.cpp  —  L298N 4-motor driver
//
//  Left side  = Motor A (front-left) + Motor C (rear-left)
//  Right side = Motor B (front-right) + Motor D (rear-right)
//
//  driveLeft / driveRight control each side independently,
//  which is the foundation for both tank drive and turning.
// ─────────────────────────────────────────────

void motorsInit() {
  ledcSetup(PWM_CH_A, PWM_FREQ, PWM_RES);
  ledcSetup(PWM_CH_B, PWM_FREQ, PWM_RES);
  ledcSetup(PWM_CH_C, PWM_FREQ, PWM_RES);
  ledcSetup(PWM_CH_D, PWM_FREQ, PWM_RES);

  ledcAttachPin(PIN_ENA, PWM_CH_A);
  ledcAttachPin(PIN_ENB, PWM_CH_B);
  ledcAttachPin(PIN_ENC, PWM_CH_C);
  ledcAttachPin(PIN_END, PWM_CH_D);

  pinMode(PIN_IN1, OUTPUT); pinMode(PIN_IN2, OUTPUT);
  pinMode(PIN_IN3, OUTPUT); pinMode(PIN_IN4, OUTPUT);
  pinMode(PIN_IN5, OUTPUT); pinMode(PIN_IN6, OUTPUT);
  pinMode(PIN_IN7, OUTPUT); pinMode(PIN_IN8, OUTPUT);
}

void driveLeft(int speed) {
  speed = constrain(speed, -SPEED_MAX, SPEED_MAX);
  if (speed >= 0) {
    digitalWrite(PIN_IN1, HIGH); digitalWrite(PIN_IN2, LOW);
    digitalWrite(PIN_IN5, HIGH); digitalWrite(PIN_IN6, LOW);
  } else {
    digitalWrite(PIN_IN1, LOW);  digitalWrite(PIN_IN2, HIGH);
    digitalWrite(PIN_IN5, LOW);  digitalWrite(PIN_IN6, HIGH);
    speed = -speed;
  }
  ledcWrite(PWM_CH_A, speed);
  ledcWrite(PWM_CH_C, speed);
}

void driveRight(int speed) {
  speed = constrain(speed, -SPEED_MAX, SPEED_MAX);
  if (speed >= 0) {
    digitalWrite(PIN_IN3, HIGH); digitalWrite(PIN_IN4, LOW);
    digitalWrite(PIN_IN7, HIGH); digitalWrite(PIN_IN8, LOW);
  } else {
    digitalWrite(PIN_IN3, LOW);  digitalWrite(PIN_IN4, HIGH);
    digitalWrite(PIN_IN7, LOW);  digitalWrite(PIN_IN8, HIGH);
    speed = -speed;
  }
  ledcWrite(PWM_CH_B, speed);
  ledcWrite(PWM_CH_D, speed);
}

void stopAll() {
  driveLeft(0);
  driveRight(0);
}

void moveForward(int speed)  { driveLeft(speed);  driveRight(speed);  }
void moveBackward(int speed) { driveLeft(-speed); driveRight(-speed); }
void turnLeft(int speed)     { driveLeft(-speed); driveRight(speed);  }
void turnRight(int speed)    { driveLeft(speed);  driveRight(-speed); }
