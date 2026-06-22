// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

package com.colorrobot.app.model

enum class DetectedColor {
    RED, GREEN, BLUE, WHITE, BLACK, UNKNOWN;

    companion object {
        fun fromString(value: String?): DetectedColor =
            entries.find { it.name == value } ?: UNKNOWN
    }
}
