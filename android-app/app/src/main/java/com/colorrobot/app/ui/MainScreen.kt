// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

package com.colorrobot.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.colorrobot.app.ble.BleState
import com.colorrobot.app.model.RobotData
import com.colorrobot.app.viewmodel.RobotViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: RobotViewModel,
    onRequestConnect: () -> Unit
) {
    val bleState by viewModel.bleState.collectAsState()
    val robotData by viewModel.robotData.collectAsState()
    val logs by viewModel.logs.collectAsState()
    val lastCommand by viewModel.lastCommand.collectAsState()

    var advancedExpanded by remember { mutableStateOf(false) }
    var logExpanded by remember { mutableStateOf(false) }

    val connected = bleState is BleState.Connected

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ColorRobot") },
                actions = {
                    StatusChip(bleState)
                    IconButton(onClick = {
                        if (connected) {
                            viewModel.disconnect()
                        } else {
                            onRequestConnect()
                        }
                    }) {
                        Icon(
                            imageVector = if (connected) Icons.Filled.BluetoothDisabled else Icons.Filled.BluetoothSearching,
                            contentDescription = if (connected) "Disconnect" else "Connect"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors()
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(4.dp)) }

            item {
                ColorSensorCard(
                    data = robotData,
                    connected = connected,
                    onCalibrate = viewModel::calibrate,
                    onResetWb = viewModel::resetWb
                )
            }

            item {
                MotorControlCard(
                    connected = connected,
                    lastCommand = lastCommand,
                    onForward = viewModel::motorForward,
                    onReverse = viewModel::motorReverse,
                    onLeft = viewModel::motorLeft,
                    onRight = viewModel::motorRight,
                    onStop = viewModel::motorStop
                )
            }

            item {
                ExpandableSectionHeader(
                    title = "Advanced",
                    expanded = advancedExpanded,
                    onToggle = { advancedExpanded = !advancedExpanded }
                )
            }
            item {
                AnimatedVisibility(visible = advancedExpanded) {
                    AdvancedCard(
                        connected = connected,
                        onSetWb = viewModel::setWb,
                        onUnpair = viewModel::unpair,
                        onSendRaw = viewModel::sendRaw
                    )
                }
            }

            item {
                ExpandableSectionHeader(
                    title = "Log",
                    expanded = logExpanded,
                    onToggle = { logExpanded = !logExpanded }
                )
            }
            item {
                AnimatedVisibility(visible = logExpanded) {
                    LogCard(logs = logs, onClear = viewModel::clearLogs)
                }
            }

            item { androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(4.dp)) }
        }
    }
}

@Composable
private fun ExpandableSectionHeader(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() },
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null
            )
        }
    }
}

@Composable
private fun StatusChip(state: BleState) {
    val (label, color) = when (state) {
        is BleState.Disconnected -> "Disconnected" to Color.Gray
        is BleState.Scanning -> "Scanning…" to Color(0xFF1E88E5)
        is BleState.Connecting -> "Connecting…" to Color(0xFF1E88E5)
        is BleState.Connected -> "Connected" to Color(0xFF43A047)
        is BleState.Error -> "Error" to Color(0xFFE53935)
    }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 4.dp)) {
        if (state is BleState.Scanning || state is BleState.Connecting) {
            CircularProgressIndicator(
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(16.dp),
                strokeWidth = 2.dp
            )
        }
        Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.15f)) {
            Text(
                text = label,
                color = color,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}
