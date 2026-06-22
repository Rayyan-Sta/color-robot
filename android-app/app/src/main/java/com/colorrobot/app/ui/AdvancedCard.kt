// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Rayyan-Sta
// Part of the ColorRobot project — see LICENSE in the repo root.

package com.colorrobot.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun AdvancedCard(
    connected: Boolean,
    onSetWb: (Float, Float, Float) -> Unit,
    onUnpair: () -> Unit,
    onSendRaw: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var wbR by remember { mutableStateOf("1.0") }
    var wbG by remember { mutableStateOf("1.0") }
    var wbB by remember { mutableStateOf("1.0") }
    var rawCommand by remember { mutableStateOf("") }
    var showUnpairConfirm by remember { mutableStateOf(false) }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Advanced",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Manual white balance",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = wbR, onValueChange = { wbR = it },
                    label = { Text("R") }, modifier = Modifier.fillMaxWidth(0.33f)
                )
                OutlinedTextField(
                    value = wbG, onValueChange = { wbG = it },
                    label = { Text("G") }, modifier = Modifier.fillMaxWidth(0.5f)
                )
                OutlinedTextField(
                    value = wbB, onValueChange = { wbB = it },
                    label = { Text("B") }, modifier = Modifier.fillMaxWidth()
                )
            }
            Button(
                onClick = {
                    val r = wbR.toFloatOrNull() ?: 1.0f
                    val g = wbG.toFloatOrNull() ?: 1.0f
                    val b = wbB.toFloatOrNull() ?: 1.0f
                    onSetWb(r, g, b)
                },
                enabled = connected,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Text("Set WB")
            }

            Text(
                text = "Raw command",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
            )
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                OutlinedTextField(
                    value = rawCommand,
                    onValueChange = { rawCommand = it },
                    label = { Text("Command") },
                    modifier = Modifier.fillMaxWidth(0.7f)
                )
                Button(
                    onClick = {
                        onSendRaw(rawCommand)
                        rawCommand = ""
                    },
                    enabled = connected,
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text("Send")
                }
            }

            OutlinedButton(
                onClick = { showUnpairConfirm = true },
                enabled = connected,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            ) {
                Text("Send UNPAIR")
            }
        }
    }

    if (showUnpairConfirm) {
        AlertDialog(
            onDismissRequest = { showUnpairConfirm = false },
            title = { Text("Unpair robot?") },
            text = { Text("This clears all BLE pairings stored on the robot. You'll need to pair again to reconnect.") },
            confirmButton = {
                TextButton(onClick = {
                    onUnpair()
                    showUnpairConfirm = false
                }) { Text("Unpair") }
            },
            dismissButton = {
                TextButton(onClick = { showUnpairConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
