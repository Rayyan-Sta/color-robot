// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

#pragma once

// ─────────────────────────────────────────────
//  motors.h  —  L298N 4-motor driver interface
// ─────────────────────────────────────────────

void motorsInit();

// Low-level: speed -255 (full reverse) to +255 (full forward)
void driveLeft(int speed);
void driveRight(int speed);

// High-level convenience
void stopAll();
void moveForward(int speed);
void moveBackward(int speed);
void turnLeft(int speed);
void turnRight(int speed);
