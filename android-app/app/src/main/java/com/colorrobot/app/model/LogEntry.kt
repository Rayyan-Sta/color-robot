// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

package com.colorrobot.app.model

enum class LogType { SENT, RECEIVED, ERROR, INFO }

data class LogEntry(
    val timestampMs: Long,
    val type: LogType,
    val text: String
)
