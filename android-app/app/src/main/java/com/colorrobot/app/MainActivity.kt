// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

package com.colorrobot.app

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.colorrobot.app.ui.ColorRobotTheme
import com.colorrobot.app.ui.MainScreen
import com.colorrobot.app.viewmodel.RobotViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: RobotViewModel by viewModels()

    private var showPermissionRationale by mutableStateOf(false)

    private val requestBlePermissions = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val allGranted = results.values.all { it }
        if (allGranted) {
            ensureBluetoothEnabledThenConnect()
        } else {
            showPermissionRationale = true
        }
    }

    private val requestEnableBluetooth = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.connect(applicationContext)
    }

    private fun requiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    private fun hasAllPermissions(): Boolean =
        requiredPermissions().all {
            androidx.core.content.ContextCompat.checkSelfPermission(this, it) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        }

    private fun startConnectFlow() {
        if (hasAllPermissions()) {
            ensureBluetoothEnabledThenConnect()
        } else {
            requestBlePermissions.launch(requiredPermissions())
        }
    }

    private fun ensureBluetoothEnabledThenConnect() {
        val adapter = BluetoothAdapter.getDefaultAdapter()
        if (adapter == null) {
            return
        }
        if (!adapter.isEnabled) {
            requestEnableBluetooth.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
        } else {
            viewModel.connect(applicationContext)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ColorRobotTheme {
                Surface(modifier = Modifier) {
                    MainScreen(
                        viewModel = viewModel,
                        onRequestConnect = { startConnectFlow() }
                    )

                    if (showPermissionRationale) {
                        AlertDialog(
                            onDismissRequest = { showPermissionRationale = false },
                            title = { Text("Bluetooth permission needed") },
                            text = {
                                Text(
                                    "ColorRobot needs Bluetooth permissions to scan for and " +
                                        "connect to the robot. Please grant them to continue."
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    showPermissionRationale = false
                                    requestBlePermissions.launch(requiredPermissions())
                                }) { Text("Try again") }
                            },
                            dismissButton = {
                                TextButton(onClick = { showPermissionRationale = false }) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
