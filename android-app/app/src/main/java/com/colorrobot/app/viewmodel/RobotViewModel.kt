// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

package com.colorrobot.app.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.colorrobot.app.ble.BleManager
import com.colorrobot.app.ble.BleState
import com.colorrobot.app.model.LogEntry
import com.colorrobot.app.model.RobotData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RobotViewModel : ViewModel() {

    val bleState: StateFlow<BleState> = BleManager.bleState

    private val _robotData = MutableStateFlow(RobotData())
    val robotData: StateFlow<RobotData> = _robotData.asStateFlow()

    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    private val _lastCommand = MutableStateFlow<String?>(null)
    val lastCommand: StateFlow<String?> = _lastCommand.asStateFlow()

    private val maxLogEntries = 200

    init {
        viewModelScope.launch {
            BleManager.robotData.collect { data ->
                _robotData.value = data
            }
        }
        viewModelScope.launch {
            BleManager.logEvents.collect { entry ->
                _logs.value = (listOf(entry) + _logs.value).take(maxLogEntries)
            }
        }
    }

    fun connect(context: Context) = BleManager.connect(context)

    fun disconnect() = BleManager.disconnect()

    fun clearLogs() {
        _logs.value = emptyList()
    }

    private fun send(command: String) {
        _lastCommand.value = command
        BleManager.sendCommand(command)
    }

    // --- Calibration ---
    fun calibrate() = send("CALIBRATE")
    fun resetWb() = send("RESET")
    fun setWb(r: Float, g: Float, b: Float) = send("SET_WB:$r,$g,$b")
    fun requestData() = send("DATA")
    fun unpair() = send("UNPAIR")

    // --- Motor control ---
    fun motorForward() = send("MOTOR:FWD")
    fun motorReverse() = send("MOTOR:REV")
    fun motorLeft() = send("MOTOR:LEFT")
    fun motorRight() = send("MOTOR:RIGHT")
    fun motorStop() = send("MOTOR:STOP")

    // --- Advanced: raw command ---
    fun sendRaw(command: String) {
        if (command.isNotBlank()) send(command.trim())
    }
}
