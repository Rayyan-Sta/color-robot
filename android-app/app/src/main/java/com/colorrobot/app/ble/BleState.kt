// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

package com.colorrobot.app.ble

sealed class BleState {
    data object Disconnected : BleState()
    data object Scanning : BleState()
    data object Connecting : BleState()
    data class Connected(val deviceName: String) : BleState()
    data class Error(val message: String) : BleState()
}
